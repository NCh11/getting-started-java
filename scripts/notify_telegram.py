#!/usr/bin/env python3
"""Telegram-уведомление о результатах UI-тестов.

Читает статистику только из JUnit XML (build/test-results/test/TEST-*.xml),
формирует plain-text сообщение и отправляет его в Telegram Bot API.

Принципы (фаза 6):
- уведомляем только при наличии реальных результатов тестов
  (success или failure тестов);
- нет XML, битый XML или 0 тестов => уведомление не отправляется (exit 0);
- нет secrets => уведомление пропускается (exit 0);
- ошибка доставки (HTTP != 200 / ok != true / timeout) => exit 1;
- секреты (token, chat_id) и URL с токеном никогда не логируются.

Только стандартная библиотека Python 3 (без внешних зависимостей).
"""

from __future__ import annotations

import argparse
import glob
import json
import os
import socket
import sys
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from typing import Iterable, List, Optional, Sequence
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen

DEFAULT_JUNIT_DIR = os.path.join("build", "test-results", "test")
DEFAULT_API_BASE = "https://api.telegram.org"
DEFAULT_TIMEOUT = 10.0


@dataclass
class Stats:
    """Агрегированная статистика прогона из JUnit XML."""

    tests: int
    failures: int
    errors: int
    skipped: int

    @property
    def passed(self) -> int:
        return max(0, self.tests - self.failures - self.errors - self.skipped)

    @property
    def status(self) -> str:
        # FAILURE при любом падении/ошибке; иначе SUCCESS.
        return "FAILURE" if (self.failures or self.errors) else "SUCCESS"


class DeliveryError(Exception):
    """Ошибка доставки уведомления (без утечки секретов в текст)."""


def log_safe(message: str) -> None:
    """Безопасный лог: только фиксированные строки без секретов."""
    print(f"[notify_telegram] {message}", file=sys.stderr)


def discover_xml(directory: str) -> List[str]:
    """Возвращает отсортированный список JUnit XML-файлов в каталоге."""
    if not os.path.isdir(directory):
        return []
    return sorted(glob.glob(os.path.join(directory, "*.xml")))


def _iter_toplevel_suites(root: ET.Element) -> Iterable[ET.Element]:
    """Итерирует только верхнеуровневые <testsuite> (без вложенных дублей)."""
    if root.tag == "testsuite":
        yield root
    elif root.tag == "testsuites":
        for child in root:
            if child.tag == "testsuite":
                yield child


def parse_junit_files(paths: Sequence[str]) -> Optional[Stats]:
    """Парсит набор JUnit XML и суммирует верхнеуровневые testsuite.

    Возвращает None, если XML битый или не найдено ни одного testsuite
    (в этом случае уведомление не отправляется).
    """
    totals = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
    parsed_any = False

    for path in paths:
        try:
            root = ET.parse(path).getroot()
        except (ET.ParseError, OSError):
            # Битый/нечитаемый XML => нет достоверных результатов => skip.
            return None

        for suite in _iter_toplevel_suites(root):
            parsed_any = True
            # Берём только атрибуты самого suite, не вложенных testsuite.
            totals["tests"] += int(suite.get("tests", "0") or 0)
            totals["failures"] += int(suite.get("failures", "0") or 0)
            totals["errors"] += int(suite.get("errors", "0") or 0)
            totals["skipped"] += int(suite.get("skipped", "0") or 0)

    if not parsed_any:
        return None
    return Stats(**totals)


def build_message(stats: Stats, ctx: dict) -> str:
    """Формирует plain-text сообщение (без parse_mode)."""
    repo = ctx.get("repo") or "unknown"
    ref = ctx.get("ref") or "unknown"
    sha = (ctx.get("sha") or "")[:7] or "unknown"

    lines = [
        f"GitHub Actions: {repo}",
        f"Branch: {ref}",
        f"Commit: {sha}",
        f"Result: {stats.status}",
        (
            "Tests: "
            f"{stats.tests} | passed: {stats.passed} | failed: {stats.failures}"
            f" | errors: {stats.errors} | skipped: {stats.skipped}"
        ),
    ]

    server = ctx.get("server_url")
    run_id = ctx.get("run_id")
    if server and repo and run_id:
        lines.append(f"Run: {server}/{repo}/actions/runs/{run_id}")

    return "\n".join(lines)


def _post_json(url: str, data: bytes, timeout: float) -> (int, bytes):
    request = Request(url, data=data, method="POST")
    with urlopen(request, timeout=timeout) as response:  # noqa: S310 (controlled url)
        return response.status, response.read()


def send_message(
    token: str,
    chat_id: str,
    text: str,
    api_base: str = DEFAULT_API_BASE,
    timeout: float = DEFAULT_TIMEOUT,
) -> None:
    """Отправляет сообщение в Telegram. Бросает DeliveryError без утечки token."""
    url = f"{api_base.rstrip('/')}/bot{token}/sendMessage"
    body = urlencode({"chat_id": chat_id, "text": text}).encode("utf-8")

    try:
        status, raw = _post_json(url, body, timeout)
    except HTTPError as exc:
        # Текст ответа и URL не логируем (URL содержит token).
        raise DeliveryError(f"HTTP status {exc.code}") from None
    except (URLError, socket.timeout, TimeoutError) as exc:
        raise DeliveryError(f"network error: {type(exc).__name__}") from None

    try:
        payload = json.loads(raw.decode("utf-8"))
    except (ValueError, UnicodeDecodeError):
        raise DeliveryError("invalid JSON response") from None

    if status != 200 or payload.get("ok") is not True:
        # Сообщение Telegram может раскрывать детали — не логируем его.
        raise DeliveryError(f"telegram ok!=true (status {status})")


def _context_from_env() -> dict:
    return {
        "repo": os.environ.get("GITHUB_REPOSITORY", ""),
        "ref": os.environ.get("GITHUB_REF_NAME", ""),
        "sha": os.environ.get("GITHUB_SHA", ""),
        "run_id": os.environ.get("GITHUB_RUN_ID", ""),
        "server_url": os.environ.get("GITHUB_SERVER_URL", ""),
    }


def parse_args(argv: Optional[Sequence[str]] = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Send UI test results to Telegram.")
    parser.add_argument("--junit-dir", default=DEFAULT_JUNIT_DIR,
                        help="Directory with JUnit XML files")
    parser.add_argument("--api-base", default=DEFAULT_API_BASE,
                        help="Telegram API base URL")
    parser.add_argument("--timeout", type=float, default=DEFAULT_TIMEOUT,
                        help="HTTP timeout in seconds")
    return parser.parse_args(argv)


def main(argv: Optional[Sequence[str]] = None) -> int:
    args = parse_args(argv)

    xml_paths = discover_xml(args.junit_dir)
    if not xml_paths:
        log_safe("No JUnit XML results; skip notification")
        return 0

    stats = parse_junit_files(xml_paths)
    if stats is None:
        log_safe("No valid JUnit XML results; skip notification")
        return 0

    if stats.tests == 0:
        # «0 тестов» нельзя выдавать за успех — не отправляем вводящее в
        # заблуждение сообщение.
        log_safe("0 tests in JUnit XML; skip notification")
        return 0

    token = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
    chat_id = os.environ.get("TELEGRAM_CHAT_ID", "").strip()
    if not token or not chat_id:
        log_safe("Secrets not set; skip notification")
        return 0

    message = build_message(stats, _context_from_env())

    try:
        send_message(token, chat_id, message, api_base=args.api_base, timeout=args.timeout)
    except DeliveryError as exc:
        log_safe(f"Telegram notification failed: {exc}")
        return 1

    log_safe(f"Telegram notification sent (status={stats.status})")
    return 0


if __name__ == "__main__":
    sys.exit(main())