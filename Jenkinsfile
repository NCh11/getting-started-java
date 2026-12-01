// Декларативный Jenkins pipeline для UI-тестов (Selenide + Allure).
//
// Те же команды, что локально и в GitHub Actions:
//   ./gradlew test ...    -> JUnit XML + Allure results
//   allure generate ...    -> HTML-отчёт
//
// Окружение (см. docs/plans/plan.md, фаза 7):
//   - агент Linux + sh (часто под root) и JDK 17+ для запуска wrapper
//     (toolchain 21 скачивается через Foojay при первой сборке);
//   - node/npm для allure-commandline@2.46.2;
//   - Chrome на агенте может отсутствовать — Selenium Manager скачает
//     Chrome for Testing + chromedriver в ИЗОЛИРОВАННЫЙ кэш build/se-cache
//     (переменная SE_CACHE_PATH), не трогая общий ~/.cache/selenium.
//
// Браузер под root: Chrome не стартует под root без --no-sandbox. Параметр
// CHROME_ARGS по умолчанию пуст (не размазываем компромисс), а флаг
// --no-sandbox добавляется УСЛОВНО и ТОЛЬКО при uid=0, с записью в лог.
// На не-root агенте флаг не добавляется.
//
// Семантика статусов:
//   - упали assertions, но есть JUnit XML + Allure results -> UNSTABLE (жёлтый);
//   - ошибка сборки / тесты не запускались / нет результатов -> FAILURE (красный).
// «0 тестов» успехом не считается. Ретраев и continue-on-error нет.
//
// Telegram-уведомления в Jenkins НЕ отправляются: только GitHub Actions (фаза 6).

pipeline {
    agent any

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '20'))
        // Не даём «зависшему» браузеру держать сборку бесконечно.
        timeout(time: 30, unit: 'MINUTES')
    }

    parameters {
        string(name: 'BASE_URL', defaultValue: 'https://github.com',
               description: 'Base URL for UI tests')
        string(name: 'BROWSER', defaultValue: 'chrome',
               description: 'Browser (chrome/firefox)')
        string(name: 'BROWSER_SIZE', defaultValue: '1366x768',
               description: 'Browser window size (e.g. 1366x768)')
        booleanParam(name: 'HEADLESS', defaultValue: true,
                     description: 'Run browser headless')
        // По умолчанию ПУСТО. --no-sandbox добавляется автоматически только
        // при запуске под root (см. стадию Verify browser). Здесь можно
        // указать дополнительные аргументы (через запятую), если нужно.
        string(name: 'CHROME_ARGS', defaultValue: '',
               description: 'Extra Chrome arguments (comma-separated). Usually empty.')
    }

    environment {
        ALLURE_REPORT_DIR = 'build/allure-report'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Print versions') {
            steps {
                sh '''
                    set +e
                    echo "=== identity ==="
                    echo "uid=$(id -u) user=$(id -un)"
                    echo "=== java ==="
                    java -version 2>&1 || echo "java not found"
                    echo "=== gradle wrapper ==="
                    ./gradlew --version --console=plain 2>&1 | head -n 15 || echo "gradlew --version failed"
                    echo "=== node/npm ==="
                    node --version 2>/dev/null || echo "node not found"
                    npm --version 2>/dev/null || echo "npm not found"
                    echo "=== system chrome ==="
                    (google-chrome --version || chromium --version || chromium-browser --version) 2>/dev/null || echo "no system chrome (Selenium Manager will provision Chrome for Testing)"
                    exit 0
                '''
            }
        }

        stage('Install Allure CLI') {
            steps {
                // Генератор отчёта — отдельный слой от JVM-адаптеров.
                // Версия закреплена (не latest), ставим ЛОКАЛЬНО в build/ (npm --prefix,
                // без -g): глобальный агент и другие сборки Jenkins не затрагиваются.
                sh '''
                    set -eu
                    WANT="2.46.2"
                    PREFIX="$WORKSPACE/build/allure-cli"
                    BIN="$PREFIX/node_modules/.bin"
                    if [ -x "$BIN/allure" ] && "$BIN/allure" --version 2>/dev/null | grep -q "$WANT"; then
                        echo "Allure CLI $WANT already present in workspace build/"
                    else
                        echo "Installing Allure CLI $WANT into workspace build/ (local, not global)"
                        npm install --prefix "$PREFIX" "allure-commandline@${WANT}"
                    fi
                    "$BIN/allure" --version
                '''
            }
        }

        stage('Verify browser') {
            steps {
                // 1) Вычисляем эффективные аргументы Chrome: базовые из параметра
                //    + --no-sandbox ТОЛЬКО под root (иначе Chrome не стартует).
                // 2) Best-effort предзагрузка Chrome for Testing в изолированный кэш.
                // 3) Если Chrome уже в кэше — дымовой запуск, доказывающий старт.
                script {
                    def uid = sh(script: 'id -u', returnStdout: true).trim()
                    def rawArgs = (params.CHROME_ARGS ?: '').toString().trim()
                    def argList = rawArgs ? rawArgs.split('[,;]+').collect { it.trim() }.findAll { it } : []
                    if (uid == '0' && !argList.contains('--no-sandbox')) {
                        echo 'Root agent detected: enabling --no-sandbox for Chrome (CI-only compromise for this agent).'
                        argList << '--no-sandbox'
                    }
                    env.EFFECTIVE_CHROME_ARGS = argList.join(',')
                    echo "Effective Chrome args: '${env.EFFECTIVE_CHROME_ARGS}'"
                }
                sh '''
                    set -eu
                    export SE_CACHE_PATH="$WORKSPACE/build/se-cache"
                    mkdir -p "$SE_CACHE_PATH"
                    chmod +x gradlew || true

                    echo "=== effective chrome args ==="
                    echo "${EFFECTIVE_CHROME_ARGS:-<empty>}"

                    # Best-effort: если selenium-manager уже распакован — предзагружаем
                    # браузер/драйвер в изолированный кэш, чтобы тесты не качали всё заново.
                    SM=$(find "$HOME/.cache/selenium" "$WORKSPACE" -type f -name 'selenium-manager' 2>/dev/null | head -n1)
                    if [ -n "$SM" ]; then
                        echo "selenium-manager: $SM"
                        SE_CACHE_PATH="$SE_CACHE_PATH" "$SM" --browser chrome --debug 2>&1 | tail -n 15 || true
                    else
                        echo "selenium-manager not found yet; Chrome for Testing will be provisioned during tests"
                    fi

                    # Дымовой запуск, только если Chrome уже в изолированном кэше.
                    CHROME=$(find "$SE_CACHE_PATH" -type f -path '*chrome/linux64*' -name chrome 2>/dev/null | head -n1)
                    if [ -n "$CHROME" ]; then
                        echo "Smoke-launching cached Chrome: $CHROME"
                        ARGS_SPACES=$(echo "${EFFECTIVE_CHROME_ARGS:-}" | tr ',' ' ')
                        # shellcheck disable=SC2086
                        "$CHROME" --headless=new --disable-gpu --dump-dom about:blank $ARGS_SPACES >/dev/null
                        echo "Chrome smoke launch OK"
                    else
                        echo "No cached Chrome yet (first run); Selenium Manager provisions it during tests"
                    fi
                '''
            }
        }

        stage('Run UI tests') {
            steps {
                script {
                    sh 'chmod +x gradlew || true'
                    // SE_CACHE_PATH изолирует кэш драйверов/браузера в build/se-cache.
                    // Кэш НЕ чистим — Selenium Manager переиспользует уже скачанные
                    // Chrome/драйвер. Общий ~/.cache/selenium агента не трогаем.
                    def testCommand = """
                        export SE_CACHE_PATH="\$WORKSPACE/build/se-cache"
                        mkdir -p "\$SE_CACHE_PATH"
                        find "\$SE_CACHE_PATH" -type f -name chromedriver -exec chmod +x {} + 2>/dev/null || true
                        # Чистим результаты ПРЕДЫДУЩИХ прогонов в этом workspace, иначе
                        # ошибка компиляции (тесты не запускались) увидит старые JUnit XML
                        # и Allure results и будет ошибочно принята за падение тестов.
                        # Кэши build/se-cache и build/allure-cli НЕ трогаем.
                        rm -rf build/test-results build/allure-results build/allure-report
                        ./gradlew test --no-daemon --console=plain --rerun-tasks \\
                          "-DbaseUrl=${params.BASE_URL}" \\
                          "-Dbrowser=${params.BROWSER}" \\
                          "-DbrowserSize=${params.BROWSER_SIZE}" \\
                          "-Dheadless=${params.HEADLESS}" \\
                          "-DchromeArgs=${env.EFFECTIVE_CHROME_ARGS}"
                    """

                    // Захватываем код возврата, чтобы отличить падение тестов от ошибки сборки.
                    def rc = sh(script: testCommand, returnStatus: true)
                    echo "Gradle exit code: ${rc}"

                    // Надёжное определение результатов: наличие файлов, а не каталога.
                    def hasJUnit = (sh(
                        script: 'ls build/test-results/test/*.xml 2>/dev/null | head -n1',
                        returnStdout: true
                    ) ?: '').trim() != ''
                    def hasAllureResults = (sh(
                        script: 'ls build/allure-results/*-result.json 2>/dev/null | head -n1',
                        returnStdout: true
                    ) ?: '').trim() != ''

                    env.HAS_JUNIT = hasJUnit ? 'true' : 'false'
                    env.HAS_ALLURE_RESULTS = hasAllureResults ? 'true' : 'false'

                    if (rc != 0) {
                        if (hasJUnit && hasAllureResults) {
                            // Тесты реально запускались и упали -> UNSTABLE.
                            // unstable() красит и стадию, и сборку в жёлтый.
                            echo 'Tests ran and failed -> marking stage and build UNSTABLE.'
                            unstable("UI tests failed (Gradle exit code ${rc}); results collected.")
                        } else {
                            // Ошибка компиляции/тесты не запускались -> FAILURE.
                            echo 'No test results (compilation error or tests did not run) -> FAILURE.'
                            error "UI tests did not produce results (Gradle exit code ${rc})."
                        }
                    }
                }
            }
        }

        stage('Generate Allure report') {
            when {
                expression { env.HAS_ALLURE_RESULTS == 'true' }
            }
            steps {
                sh '''
                    BIN="$WORKSPACE/build/allure-cli/node_modules/.bin"
                    "$BIN/allure" generate build/allure-results -c -o build/allure-report --name "UI Tests"
                    echo "Allure report generated in build/allure-report"
                '''
            }
        }
    }

    post {
        always {
            // Публикация JUnit XML (если есть). Упавшие тесты дают UNSTABLE, не «зелёный».
            junit allowEmptyResults: true, testResults: 'build/test-results/test/*.xml'

            // Сохраняем диагностику при любом исходе (только архив сборки, не в git).
            archiveArtifacts allowEmptyArchive: true,
                artifacts: 'build/allure-results/**, build/allure-report/**, build/test-results/**',
                fingerprint: true
        }
        unstable {
            echo 'Build result: UNSTABLE (tests failed but produced results).'
        }
        failure {
            echo 'Build result: FAILURE (compilation error or tests did not run).'
        }
        success {
            echo 'Build result: SUCCESS.'
        }
    }
}