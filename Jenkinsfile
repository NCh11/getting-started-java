// Декларативный Jenkins pipeline для UI-тестов (Selenide + Allure).
//
// Те же команды, что локально и в GitHub Actions:
//   ./gradlew test ...   -> JUnit XML + Allure results
//   allure generate ...   -> HTML-отчёт
//
// Окружение (см. docs/plans/plan.md, фаза 7):
//   - агент Linux с label 'ui-tests' (если другого нет — agent any);
//   - JDK 17+ для запуска wrapper (toolchain сам скачает JDK 21 через Foojay);
//   - установленный Chrome и node/npm на агенте.
//
// Telegram-уведомления здесь НЕ отправляются: они остаются только в GitHub Actions.
//
// Семантика статусов:
//   - упали assertions, но JUnit XML есть   -> UNSTABLE (жёлтый);
//   - ошибка сборки / тесты не запускались    -> FAILURE (красный);
//   - всё зелёное                             -> SUCCESS.
// «0 тестов» успехом не считается.

pipeline {
    agent any

    options {
        timestamps()
        // Не затираем диагностику старых сборок.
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
        // ВАЖНО: по умолчанию пусто. --no-sandbox — компромисс конкретного
        // runner (как в GitHub Actions); не переносим его как универсальную
        // настройку. На агенте без sandbox-ограничений оставляйте пусто.
        string(name: 'CHROME_ARGS', defaultValue: '',
               description: 'Chrome arguments (comma-separated). Leave empty unless agent needs it.')
    }

    environment {
        // Флаг наличия собранного Allure-отчёта (нужен в post всегда()).
        ALLURE_REPORT_DIR = 'build/allure-report'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Print toolchain versions') {
            steps {
                sh '''
                    set -x
                    java -version 2>&1 || echo "java not found"
                    ./gradlew --version --console=plain || true
                    node --version 2>/dev/null || echo "node not found"
                    npm --version 2>/dev/null || echo "npm not found"
                    (google-chrome --version 2>/dev/null || chromium --version 2>/dev/null || echo "no chrome/chromium on PATH")
                '''
            }
        }

        stage('Install Allure CLI') {
            steps {
                // Генератор отчёта — отдельный слой от JVM-адаптеров.
                // Версия закреплена (не latest), как в GitHub Actions.
                // Устанавливаем ЛОКАЛЬНО в build/ (npm --prefix, без -g):
                // глобальный агент и другие сборки Jenkins не затрагиваются.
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

        stage('Diagnose WebDriver') {
            steps {
                // Диагностика окружения агента (не ломает сборку): есть ли
                // chromedriver в PATH, доступны ли CfT-эндпоинты и что
                // сообщает selenium-manager при попытке получить драйвер.
                sh '''
                    set +e
                    echo "=== chromedriver in PATH ==="
                    command -v chromedriver && chromedriver --version || echo "chromedriver not in PATH"
                    echo "=== chrome version ==="
                    (google-chrome --version || chromium --version) 2>/dev/null || echo "no chrome/chromium"
                    echo "=== CfT reachability ==="
                    curl -s -m 15 -o /dev/null -w "known-good-versions: HTTP %{http_code}\\n" \
                        https://googlechromelabs.github.io/chrome-for-testing/known-good-versions-with-downloads.json || echo "curl known-good failed"
                    curl -s -m 15 -o /dev/null -w "storage.googleapis: HTTP %{http_code}\\n" \
                        https://storage.googleapis.com/chrome-for-testing-public/ || echo "curl storage failed"
                    echo "=== existing chromedriver in caches ==="
                    find "$HOME/.cache/selenium" "$WORKSPACE/build/se-cache" -name 'chromedriver*' 2>/dev/null | head -n 20
                    echo "=== selenium-manager run (debug) ==="
                    SM=$(find "$HOME/.cache/selenium" "$WORKSPACE" -type f -name 'selenium-manager' 2>/dev/null | head -n1)
                    echo "selenium-manager: ${SM:-not found}"
                    if [ -n "$SM" ]; then
                        SE_CACHE_PATH="$WORKSPACE/build/se-cache" "$SM" --browser chrome --debug 2>&1 | tail -n 80
                    fi
                    exit 0
                '''
            }
        }

        stage('Run UI tests') {
            steps {
                // ./gradlew test с теми же -D, что локально и в GitHub Actions.
                // Нет ретраев и continue-on-error: падение не маскируется.
                script {
                    // Страховка: гарантируем execute-bit на gradlew (в git 100755,
                    // но на некоторых агентах checkout может сбросить права).
                    sh 'chmod +x gradlew || true'
                    // Selenium Manager: кэш драйверов/браузера изолирован в
                    // build/se-cache через официальную переменную SE_CACHE_PATH.
                    // Общий ~/.cache/selenium агента НЕ трогаем.
                    // ВАЖНО: кэш НЕ чистим — Selenium Manager переиспользует уже
                    // скачанные Chrome/драйвер (на агенте Chrome в системе не
                    // установлен, менеджер качает Chrome for Testing в кэш).
                    // Ранее rm -rf кэша удалял драйвер перед тестами ->
                    // "Cannot run program chromedriver: error: 2".
                    sh '''
                        export SE_CACHE_PATH="$WORKSPACE/build/se-cache"
                        mkdir -p "$SE_CACHE_PATH"
                        echo "SE_CACHE_PATH=$SE_CACHE_PATH"
                        # Гарантируем execute-bit на уже скачанном драйвере (если есть).
                        find "$SE_CACHE_PATH" -type f -name chromedriver -exec chmod +x {} + 2>/dev/null || true
                        echo "Chrome in PATH: $(google-chrome --version 2>/dev/null || echo 'not installed (Selenium Manager uses cached Chrome for Testing)')"
                    '''
                    def chromeArgs = params.CHROME_ARGS?.toString() ?: ''
                    def testCommand = """
                        export SE_CACHE_PATH="\$WORKSPACE/build/se-cache"
                        ./gradlew test --no-daemon --console=plain --rerun-tasks \
                          "-DbaseUrl=${params.BASE_URL}" \
                          "-Dbrowser=${params.BROWSER}" \
                          "-DbrowserSize=${params.BROWSER_SIZE}" \
                          "-Dheadless=${params.HEADLESS}" \
                          "-DchromeArgs=${chromeArgs}"
                    """

                    // Захватываем код возврата так, чтобы успеть отличить
                    // падение тестов от ошибки сборки.
                    def rc = sh(script: testCommand, returnStatus: true)
                    echo "Gradle exit code: ${rc}"

                    def hasJUnit = fileExists('build/test-results/test')
                    def hasAllureResults = (sh(
                        script: 'ls build/allure-results/*-result.json 2>/dev/null | head -n1',
                        returnStdout: true
                    ) ?: '').trim()

                    env.HAS_JUNIT = hasJUnit ? 'true' : 'false'
                    env.HAS_ALLURE_RESULTS = hasAllureResults ? 'true' : 'false'

                    if (rc != 0) {
                        if (hasJUnit && hasAllureResults) {
                            // Тесты реально запускались и упали -> UNSTABLE.
                            // unstable() красит И стадию, И сборку в жёлтый
                            // (currentBuild.result='UNSTABLE' красит только сборку,
                            // из-за чего стадия оставалась зелёной — это путало).
                            echo 'Tests ran and failed -> marking stage and build UNSTABLE.'
                            unstable("UI tests failed (Gradle exit code ${rc}); results collected.")
                        } else {
                            // Ошибка компиляции или тесты не запускались -> FAILURE.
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
            // Публикация JUnit XML (если есть). Порог не обнуляем:
            // упавшие тесты дают UNSTABLE, а не «зелёный».
            junit allowEmptyResults: true, testResults: 'build/test-results/test/*.xml'

            // Сохраняем диагностику при любом исходе (не коммитим — только архив сборки).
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