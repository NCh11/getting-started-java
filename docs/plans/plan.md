# План выполнения и результаты по фазам

Документ ведётся по всем фазам домашнего задания (вариант A, фазы 0–8).
Каждая фаза дописывается отдельным разделом: цель → что сделано →
команды и фактический результат → ограничения → статус.

## Сводка статусов фаз

| Фаза | Название | Статус |
|---|---|---|
| 0 | Baseline | ✅ выполнено |
| 1 | TestBase и воспроизводимость | ✅ выполнено |
| 2 | Ещё два теста | ✅ выполнено |
| 3 | Page Object | ✅ выполнено |
| 4 | Allure-отчёты | ✅ выполнено |
| 5 | GitHub Actions | ✅ выполнено |
| 6 | Telegram-уведомления | ✅ выполнено |
| 7 | Jenkins Pipeline | ✅ выполнено (реальный Jenkins: success, UNSTABLE, FAILURE проверены) |
| 8 | Финал — mini-review | ✅ выполнено (чистый checkout, гигиена git, корректные статусы CI; Jenkins проверен на локальном инстансе в Docker) |

---

## Фаза 0 — Baseline

Статус: **выполнено** (baseline задокументирован, исходный тест прошёл).

Цель фазы: понять, что есть в проекте, и зафиксировать точку отсчёта
(фактические версии, состояние исходников, реальный результат запуска).

## Исходное состояние репозитория

- Ветка: `dev_phases`, fork `NCh11/getting-started-java` (origin: `https://github.com/NCh11/getting-started-java.git`).
- Под git отслеживаются: `.gitignore`, `build.gradle`, `docs/homework.md`, `src/test/java/SearchTests.java`.
- **Gradle Wrapper: отсутствует.** Файлов `gradlew`, `gradlew.bat`, `gradle/` в рабочей папке нет и в git они не хранятся.
- `.gitignore` содержит только `.gradle/` и `build/` — неполный (не игнорирует `.idea/`, `allure-results/`, `node_modules/` и пр.). Это ограничение, которое будет учтено в последующих фазах.

## Состав проекта

`build.gradle`:
- плагин `java-library`;
- `repositories { mavenCentral() }`;
- зависимости (test):
  - `com.codeborne:selenide:7.18.2`;
  - `org.junit.jupiter:junit-jupiter:6.1.3`;
  - `org.junit.platform:junit-platform-launcher` (testRuntimeOnly);
- `options.encoding = 'UTF-8'` для всех `JavaCompile`;
- `test { useJUnitPlatform() }`.

Исходный тест `src/test/java/SearchTests.java`:
- один тест `successfulSearchTest()`;
- открывает `https://github.com/search`;
- вводит `qa.guru` в поле `[aria-label='Search GitHub']`, нажимает Enter;
- проверяет наличие `QA.GURU` в `[data-testid='results-list']`.

## Фактические версии (не из предположений, а из `--version` и отчёта зависимостей)

| Компонент | Версия |
|---|---|
| OS | Windows 11 10.0 amd64 |
| JDK (launcher/daemon JVM) | Eclipse Adoptium **17.0.15+6** (Temurin) |
| Gradle | **8.10.2** (build time 2024-09-23, Groovy 3.0.22, Kotlin 1.9.24) |
| Selenide | **7.18.2** (`selenide` + `selenide-core`) |
| Selenium (транзитивно) | **4.49.0** (`selenium-java` и подмодули) |
| JUnit Jupiter | **6.1.3** (api, engine, params) |
| JUnit Platform | **6.1.3** (launcher, engine, commons) |
| SLF4J API (транзитивно) | 2.0.19 (провайдера логирования нет) |
| commons-lang3 | 3.20.0 |
| commons-io | 2.22.0 |
| byte-buddy | 1.18.13 |

Полный граф зависимостей получен командой:

```
gradle dependencies --configuration testRuntimeClasspath --console=plain
```

## Команды и результаты

Так как системного `gradle` в PATH нет (и wrapper отсутствует), использован
распакованный дистрибутив Gradle 8.10.2 из локального кэша wrapper-дистрибутивов:

- Путь к Gradle: `<GRADLE_USER_HOME>\wrapper\dists\gradle-8.10.2-bin\<hash>\gradle-8.10.2\bin\gradle.bat`
  (локальный кэш пользователя, в документ не переносится буквальный путь)

### Gradle / JVM

```
gradle --version
Gradle 8.10.2
Launcher JVM: 17.0.15 (Eclipse Adoptium 17.0.15+6)
Daemon JVM:   jdk-17.0.15.6-hotspot (current Java home)
OS: Windows 11 10.0 amd64
```

### Запуск теста

```
gradle test --console=plain
```

Вывод консоли (видимая часть):

```
> Task :compileJava NO-SOURCE
> Task :processResources NO-SOURCE
> Task :classes UP-TO-DATE
> Task :compileTestJava UP-TO-DATE
> Task :processTestResources NO-SOURCE
```

Результат подтверждён по XML-отчёту `build/test-results/test/TEST-SearchTests.xml`:

```xml
<testsuite name="SearchTests" tests="1" skipped="0" failures="0" errors="0"
           timestamp="<timestamp>" hostname="<hostname>" time="2.031">
  <testcase name="successfulSearchTest()" classname="SearchTests" time="2.031"/>
</testsuite>
```

Итог: **1 тест, 0 skipped, 0 failures, 0 errors** — исходный тест зелёный.

### Предупреждения в stderr (не ошибки)

```
SLF4J(W): No SLF4J providers were found.
SLF4J(W): Defaulting to no-operation (NOP) logger implementation
WARNING: Unable to find CDP implementation matching 158
```

- Отсутствует SLF4J-провайдер → логи Selenium/Selenide не выводятся (NOP). Кандидат на исправление в фазе 4 (Allure/вложения), не влияет на статус теста.
- `Unable to find CDP implementation matching 158`: локальный Chrome версии 158, а Selenium 4.49.0 содержит devtools-модули до v153. Тест при этом проходит (CDP используется только для части функций), но это ограничение версии драйвера/браузера.

## Ограничения и риски

- **Внешняя зависимость от github.com**: тест ходит в реальный внешний сайт. Нестабильность сети и троттлинг (HTTP 429) — внешний фактор, не повод для ретраев.
- **Нет wrapper**: на любой другой машине запуск воспроизводится только при наличии Gradle 8.10.2. Исправляется в фазе 1 (`gradle wrapper` + проверка SHA-256).
- **Нет toolchain**: Java 17 фиксируется неявно (текущий JDK). В фазе 1 — Java toolchain.
- **Неполный `.gitignore`**: пока не игнорируются `.idea/`, `allure-results/`, `node_modules/` и т.п.
- **CDP mismatch (Chrome 158 vs devtools ≤ v153)** — при работе с CDP-функциями могут быть проблемы; для базового UI-поиска не блокирует.
- **Нет SLF4J-провайдера** — диагностика в логах ограничена.

## Критерий фазы 0

Есть задокументированный baseline с реальным результатом запуска — **выполнено**:
тест `successfulSearchTest` прошёл (XML-отчёт подтверждает `failures=0 errors=0`).

---

## Фаза 1 — TestBase и воспроизводимость

Статус: **выполнено** (воспроизводимый запуск через wrapper, toolchain 21,
TestBase с параметрами; проверки defaults / `-D` / закрытия браузера пройдены).

Цель фазы: одинаковый запуск на любой машине — зафиксировать Gradle и Java,
вынести настройку Selenide в `TestBase`, параметризовать запуск через `-D`.

## Что сделано

### Gradle Wrapper
- Сгенерирован штатной командой из локального дистрибутива Gradle 8.10.2:
  `gradle wrapper --gradle-version 8.10.2 --distribution-type bin`.
- Появились: `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`,
  `gradle/wrapper/gradle-wrapper.properties`.
- В `gradle-wrapper.properties` добавлен `distributionSha256Sum` —
  **официальный** SHA-256 дистрибутива `gradle-8.10.2-bin.zip`:

  ```
  distributionSha256Sum=31c55713e40233a8303827ceb42ca48a47267a0ad4bab9177123121e71524c26
  ```

  Значение получено из официального источника
  `https://services.gradle.org/distributions/gradle-8.10.2-bin.zip.sha256`,
  не по памяти модели.

### Java toolchain 21
- В `build.gradle` добавлен блок:
  ```groovy
  java {
      toolchain {
          languageVersion = JavaLanguageVersion.of(21)
      }
  }
  ```
- На машине был только JDK 17, поэтому в новый `settings.gradle` подключён
  Foojay resolver convention:
  ```groovy
  plugins {
      id 'org.gradle.toolchains.foojay-resolver-convention' version '0.8.0'
  }
  rootProject.name = 'getting-started-java'
  ```
- При первом запуске Gradle автоматически скачал JDK 21 (Temurin) в
  `~/.gradle/jdks`. `gradlew -q javaToolchains` подтверждает наличие:
  - Eclipse Temurin JDK 17.0.15+6 (language 17);
  - **Eclipse Temurin JDK 21.0.13.1+2-LTS (language 21)** — используется toolchain.
- Факт запуска теста именно на 21 подтверждён печатью
  `System.getProperty("java.version")` изнутри теста: `21.0.13.1`.

### TestBase
- Создан `src/test/java/TestBase.java` (в корне, без package — синхронно с
  текущим расположением теста):
  - `@BeforeEach`: чтение системных свойств в `Configuration`:
    - `Configuration.baseUrl = System.getProperty("baseUrl", "https://github.com")`
    - `Configuration.browser = System.getProperty("browser", "chrome")`
    - `Configuration.browserSize = System.getProperty("browserSize", "1366x768")`
    - `Configuration.headless = Boolean.parseBoolean(System.getProperty("headless", "false"))`
  - `@AfterEach`: `Selenide.closeWebDriver()`.
- `SearchTests` теперь `extends TestBase`.
- Тест переведён на относительный URL: `open("/search")` вместо
  захардкоженного `open("https://github.com/search")`, чтобы параметр
  `baseUrl` реально влиял на запуск.

### Проброс `-D` из Gradle в тестовую JVM
- В блоке `test {}` пробрасываются **только** параметры запуска
  (`baseUrl`, `browser`, `browserSize`, `headless`) через `systemProperty`:
  ```groovy
  test {
      useJUnitPlatform()
      ["baseUrl", "browser", "browserSize", "headless"].each { key ->
          def value = System.getProperty(key)
          if (value != null) {
              systemProperty key, value
          }
      }
  }
  ```
- Все системные свойства без разбора не передаются.

## Команды и фактический результат

### Wrapper
```
gradlew.bat --version --console=plain
Gradle 8.10.2
Launcher JVM: 17.0.15 (Eclipse Adoptium 17.0.15+6)
```
Корректно: wrapper подтянул дистрибутив 8.10.2 и прошёл проверку SHA-256.

### Defaults (сборка и тест)
```
gradlew.bat test --console=plain --rerun-tasks
BUILD SUCCESSFUL
```
XML-отчёт `build/test-results/test/TEST-SearchTests.xml`:
```xml
<testsuite name="SearchTests" tests="1" skipped="0" failures="0" errors="0" ...>
  <testcase name="successfulSearchTest()" classname="SearchTests" .../>
</testsuite>
```
Значения параметров внутри тестовой JVM без `-D`: `baseUrl/browser/browserSize/headless = null`
(используются defaults из `TestBase`), `java.version=21.0.13.1`.

### Переопределение через `-D`
```
gradlew.bat test --console=plain --rerun-tasks "-Dheadless=true" "-DbrowserSize=1920x1080" "-DbaseUrl=https://github.com" "-Dbrowser=chrome"
```
Тест прошёл (BUILD SUCCESSFUL), изнутри тестовой JVM:
```
DIAG java.version=21.0.13.1
DIAG baseUrl=https://github.com
DIAG browser=chrome
DIAG browserSize=1920x1080
DIAG headless=true
```
Параметры действительно доехали **внутрь** тестовой JVM (headless-прогон зелёный).

### Контролируемое падение
- Временно сломан assertion (`text("THIS_TEXT_MUST_NOT_EXIST")`).
- Результат: `failures=1`, `BUILD FAILED`, в отчёте сохранены
  screenshot и page source.
- После падения проверены процессы: `Get-Process chromedriver,chrome` →
  **NO LEFTOVER PROCESSES** — браузер закрыт корректно и при падении.
- Assertion восстановлен в исходный (`text("QA.GURU")`), временная диагностика
  из теста удалена.

### Финальный прогон
```
gradlew.bat test --console=plain --rerun-tasks
BUILD SUCCESSFUL — failures=0 errors=0
```

## Ограничения и риски

- **Firefox не проверялся**: на машине установлен только Chrome 158; прогон
  с `-Dbrowser=firefox` не выполнялся (браузера нет). Проверка переопределения
  сделана на Chrome (`browser`, `browserSize`, `headless`, `baseUrl`).
- **JDK 21 скачивается Foojay** в `~/.gradle/jdks` при первой сборке — нужен
  доступ в интернет и место на диске на новой машине.
- **CDP mismatch (Chrome 158 vs devtools в Selenium 4.49.0 ≤ v153)** остаётся,
  на базовый UI-поиск не влияет.
- **Нет SLF4J-провайдера** — логи по-прежнему NOP (кандидат на фазу 4).
- `.gitignore` пока не расширен (`.idea/`, `allure-results/` и пр.) — будет
  закрыто в следующих фазах.

## Критерий фазы 1

- Тест проходит с defaults и с переопределёнными `-D` — **выполнено**.
- Передача параметров подтверждена внутри тестовой JVM — **выполнено**.
- Браузер закрыт и после успеха, и после контролируемого падения
  (assertion возвращён) — **выполнено**.

---

## Фаза 2 — Ещё два теста

Статус: **выполнено** (добавлены два независимых детерминированных
сценария, проверены в реальном UI; итого 3 теста зелёные с defaults и в headless).

Цель фазы: независимые детерминированные сценарии — без привязки к числу
результатов, порядку выдачи и изменяемым данным; только ожидания Selenide,
без `sleep`. Сценарии проверены в реальном UI до написания кода.

## Выбранные сценарии

1. **Позитивный — поиск с переходом в конкретный репозиторий**
   - Поиск `github/gitignore`, переход по ссылке `a[href='/github/gitignore']`
     в результатах, проверка страницы репозитория.
   - Не привязан к порядку/количеству результатов: клик по ссылке с точным
     `href`, а не «по позиции в списке».
2. **Empty state — запрос `stars:<0`**
   - Логически невозможный фильтр (число звёзд < 0) даёт пустую выдачу.
   - Семантика запроса проверена в реальном UI: GitHub показывает
     `0 results` и заголовок «Your search did not match any repositories».

## Проверка в реальном UI (до кода)

Оба сценария проверены временным исследовательским (spike) тестом в Chrome;
наблюдения (URL, заголовки, ссылки, тексты, `data-testid`) фиксировались
в `build/spike-observations.txt`. После проверки spike-тест удалён.

### Позитивный сценарий — наблюдения
- URL выдачи: `https://github.com/search?q=github%2Fgitignore&type=repositories`
  (`title=Repository search results · GitHub`).
- В результатах присутствует ссылка `a[href='/github/gitignore']`
  (текст `github/gitignore`), `exists=true`, `visible=true`.
- После клика: URL `https://github.com/github/gitignore`,
  заголовок `GitHub - github/gitignore: A collection of useful .gitignore templates`,
  есть `[data-testid='repo-name-link']` (текст `gitignore`) и
  `meta[property='og:url']` с `content=https://github.com/github/gitignore`.

### Empty state — наблюдения
- URL выдачи: `https://github.com/search?q=stars%3A%3C0&type=repositories`.
- `[data-testid='results-list']` **отсутствует** (`ElementNotFound`).
- Показано `0 results` и заголовок `h3` = «Your search did not match any repositories».
- У блока пустого состояния нет стабильного `data-testid`; CSS-классы
  хешированы (`headerContent__3QkdHr` и т.п.) — использовать их нельзя,
  поэтому локатор для проверки — `h3` с текстом пустого состояния.

## Что сделано

Добавлены два теста в `src/test/java/SearchTests.java` (стиль сохранён:
`extends TestBase`, Selenide-условия, без `sleep`, без привязки к числу/порядку
результатов). Исходный `successfulSearchTest()` не изменён.

```java
@Test
void searchAndOpenRepositoryTest() {
    open("/search");
    $("[aria-label='Search GitHub']").setValue("github/gitignore").pressEnter();
    $("[data-testid='results-list'] a[href='/github/gitignore']")
            .shouldBe(visible)
            .click();
    $("[data-testid='repo-name-link']").shouldHave(text("gitignore"));
    $("meta[property='og:url']").shouldHave(
            attribute("content", "https://github.com/github/gitignore"));
}

@Test
void searchWithImpossibleStarsFilterShowsEmptyStateTest() {
    open("/search");
    $("[aria-label='Search GitHub']").setValue("stars:<0").pressEnter();
    $("h3").shouldHave(text("Your search did not match any repositories"));
}
```

Особенности выбора локаторов:
- Позитивный тест сверяет и видимый заголовок репозитория
  (`[data-testid='repo-name-link']` → `gitignore`), и точный URL через
  `meta[og:url]` — это устойчивее, чем проверка `title`/`h1`, и не зависит
  от порядка результатов поиска.
- Empty state проверяется по тексту `h3`, т.к. список результатов на странице
  отсутствует, а стабильного `data-testid` у блока нет.

## Команды и фактический результат

Все прогоны через wrapper, пустой `build/test-results` перед каждым запуском
не требуется (`--rerun-tasks`). Статус подтверждён по XML-отчёту
`build/test-results/test/TEST-SearchTests.xml`.

### Позитивный тест отдельно
```
gradlew.bat test --tests "SearchTests.searchAndOpenRepositoryTest" --console=plain --rerun-tasks
```
```xml
<testsuite name="SearchTests" tests="1" skipped="0" failures="0" errors="0" ...>
  <testcase name="searchAndOpenRepositoryTest()" classname="SearchTests" time="3.142"/>
</testsuite>
```

### Empty-state тест отдельно
```
gradlew.bat test --tests "SearchTests.searchWithImpossibleStarsFilterShowsEmptyStateTest" --console=plain --rerun-tasks
```
```xml
<testsuite name="SearchTests" tests="1" skipped="0" failures="0" errors="0" ...>
  <testcase name="searchWithImpossibleStarsFilterShowsEmptyStateTest()" classname="SearchTests" time="1.976"/>
</testsuite>
```

### Весь набор с defaults
```
gradlew.bat test --console=plain --rerun-tasks
```
```xml
<testsuite name="SearchTests" tests="3" skipped="0" failures="0" errors="0" ...>
  <testcase name="searchWithImpossibleStarsFilterShowsEmptyStateTest()" classname="SearchTests" time="1.765"/>
  <testcase name="successfulSearchTest()" classname="SearchTests" time="1.443"/>
  <testcase name="searchAndOpenRepositoryTest()" classname="SearchTests" time="2.028"/>
</testsuite>
```
Итог: **3 теста, 0 skipped, 0 failures, 0 errors**.

### Весь набор в headless
```
gradlew.bat test --console=plain --rerun-tasks "-Dheadless=true"
BUILD SUCCESSFUL
```
```xml
<testsuite name="SearchTests" tests="3" skipped="0" failures="0" errors="0"
           timestamp="2026-11-29T16:56:36" ...>
  <testcase name="searchWithImpossibleStarsFilterShowsEmptyStateTest()" classname="SearchTests" time="1.7"/>
  <testcase name="successfulSearchTest()" classname="SearchTests" time="1.431"/>
  <testcase name="searchAndOpenRepositoryTest()" classname="SearchTests" time="2.02"/>
</testsuite>
```
`-Dheadless=true` доехал в тестовую JVM (прогон без видимого окна), все 3 теста зелёные.

## Ограничения и риски

- **Внешняя зависимость от github.com**: все тесты ходят в реальный сайт.
  Серия быстрых прогонов провоцирует GitHub HTTP 429 — это внешний фактор,
  не повод для ретраев. При 429 нужно выждать и зафиксировать факт.
- **Empty state опирается на текст UI** («Your search did not match any
  repositories») и семантику `stars:<0`. При изменении формулировки/парсинга
  запроса на стороне GitHub тест потребует обновления локатора. Стабильного
  `data-testid` у блока пустого состояния нет.
- **Позитивный тест зависит от наличия репозитория `github/gitignore`** —
  это широко известный стабильный публичный репозиторий, но это внешние данные.
- **CDP mismatch (Chrome 158 vs devtools ≤ v153)** и **отсутствие
  SLF4J-провайдера** остаются (как в фазах 0–1), на эти тесты не влияют.
- Временный spike-тест и файлы наблюдений (`build/spike-observations.txt`,
  `build/last-*-output.txt`) — вне git (`build/` в `.gitignore`), в набор
  тестов не входят.

## Критерий фазы 2

- Каждый тест проходит отдельно — **выполнено** (`tests=1, failures=0` для обоих).
- Весь набор проходит с defaults — **выполнено** (`tests=3, failures=0`).
- Весь набор проходит в headless — **выполнено** (`tests=3, failures=0`).
- Сценарии проверены в реальном UI до написания кода, без `sleep` и без
  привязки к числу/порядку результатов — **выполнено**.

---

## Фаза 3 — Page Object

Статус: **выполнено** (сценарии вынесены в Page Object, все 3 теста зелёные,
локаторы и assertions не изменились по сравнению с коммитом до рефакторинга `8fe99c3`).

Цель фазы: читаемые сценарии и изолированные локаторы — стиль согласован до
реализации, локаторы/assertions/порядок проверок не меняются.

## Согласованный стиль

- **Fluent API**: методы страниц возвращают ту страницу, на которой оказался тест
  (`SearchPage.open()` → `SearchPage`, `searchFor()` → `SearchResultsPage`,
  `openRepository()` → `RepositoryPage`); `should…`-методы возвращают `this`.
- Проверки — **только в `should…`-методах** страниц; в тестах нет прямых
  `shouldHave`/`shouldBe` по элементам.
- Локаторы — `private final SelenideElement`-поля внутри страниц.
- Имена action-методов — действия пользователя (`open`, `searchFor`,
  `openRepository`), имена проверок — `shouldHaveResult`, `shouldBeEmpty`,
  `shouldHaveName`, `shouldHaveCanonicalUrl`.
- Компоненты не выделялись: реально повторяющихся блоков между страницами нет.

## Что сделано

Новая структура (package `pages` + package `tests`):

```
src/test/java/
├── pages/
│   ├── SearchPage.java
│   ├── SearchResultsPage.java
│   └── RepositoryPage.java
└── tests/
    ├── TestBase.java
    └── SearchTests.java
```

- `pages.SearchPage`: `private final SelenideElement searchInput = $("[aria-label='Search GitHub']")`;
  `open()` → `open("/search")`, `searchFor(String query)` → `setValue(query).pressEnter()` и
  возврат `new SearchResultsPage()`.
- `pages.SearchResultsPage`: `resultsList = $("[data-testid='results-list']")`,
  `emptyStateTitle = $("h3")`; `shouldHaveResult(text)` → `resultsList.shouldHave(text)`,
  `shouldBeEmpty()` → `emptyStateTitle.shouldHave(text("Your search did not match any repositories"))`,
  `openRepository(href)` → клик по `resultsList.$("a[href='"+href+"']")` с `shouldBe(visible)`
  и возврат `new RepositoryPage()`.
- `pages.RepositoryPage`: `repoNameLink = $("[data-testid='repo-name-link']")`,
  `ogUrlMeta = $("meta[property='og:url']")`; `shouldHaveName(name)` и
  `shouldHaveCanonicalUrl(url)` — проверки `text` и `attribute("content", …)`.
- `tests.TestBase` — перенесён из default package без изменения логики
  (настройка Selenide из `-D` + `closeWebDriver()`).
- `tests.SearchTests` — перенесён в package `tests`, сценарии читаются как цепочки:
  ```java
  new SearchPage().open().searchFor("qa.guru").shouldHaveResult("QA.GURU");

  new SearchPage().open()
          .searchFor("github/gitignore")
          .openRepository("/github/gitignore")
          .shouldHaveName("gitignore")
          .shouldHaveCanonicalUrl("https://github.com/github/gitignore");

  new SearchPage().open().searchFor("stars:<0").shouldBeEmpty();
  ```
- Старые файлы `src/test/java/SearchTests.java` и `src/test/java/TestBase.java`
  удалены (проверено: `REMOVED OK`), чтобы не было дублей классов.

## Команды и фактический результат

Все прогоны через wrapper (PowerShell), статус подтверждён по XML-отчёту
`build/test-results/test/TEST-tests.SearchTests.xml`.

### Весь набор с defaults
```
.\gradlew.bat test --console=plain --rerun-tasks
```
```xml
<testsuite name="tests.SearchTests" tests="3" skipped="0" failures="0" errors="0"
           timestamp="2026-11-29T17:52:38" hostname="ANN-PC" time="6.623">
  <testcase name="searchWithImpossibleStarsFilterShowsEmptyStateTest()" classname="tests.SearchTests" time="2.151"/>
  <testcase name="successfulSearchTest()" classname="tests.SearchTests" time="1.794"/>
  <testcase name="searchAndOpenRepositoryTest()" classname="tests.SearchTests" time="2.677"/>
</testsuite>
```
Итог: **3 теста, 0 skipped, 0 failures, 0 errors**.

### Весь набор в headless
```
.\gradlew.bat test --console=plain --rerun-tasks "-Dheadless=true"
```
```xml
<testsuite name="tests.SearchTests" tests="3" skipped="0" failures="0" errors="0"
           timestamp="2026-11-29T17:49:56" hostname="ANN-PC" time="6.307">
```
Итог: **3 теста, 0 failures, 0 errors**.

### Каждый тест отдельно
```
.\gradlew.bat test --tests "tests.SearchTests.successfulSearchTest" --console=plain --rerun-tasks
<testsuite name="tests.SearchTests" tests="1" skipped="0" failures="0" errors="0" timestamp="2026-11-29T17:50:46" time="1.715">

.\gradlew.bat test --tests "tests.SearchTests.searchAndOpenRepositoryTest" --console=plain --rerun-tasks
<testsuite name="tests.SearchTests" tests="1" skipped="0" failures="0" errors="0" timestamp="2026-11-29T17:51:17" time="2.982">

.\gradlew.bat test --tests "tests.SearchTests.searchWithImpossibleStarsFilterShowsEmptyStateTest" --console=plain --rerun-tasks
<testsuite name="tests.SearchTests" tests="1" skipped="0" failures="0" errors="0" timestamp="2026-11-29T17:51:38" time="1.936">
```
Все три теста проходят и по отдельности (`tests=1, failures=0`).

### Сверка с коммитом до рефакторинга
```
git show 8fe99c3:src/test/java/SearchTests.java
```
Локаторы (`[aria-label='Search GitHub']`, `[data-testid='results-list']`,
`a[href='/github/gitignore']`, `[data-testid='repo-name-link']`,
`meta[property='og:url']`, `h3`), assertions (`text("QA.GURU")`,
`text("gitignore")`, `attribute("content", …)`, `text("Your search did not match any repositories")`)
и порядок проверок перенесены без изменений.

## Ограничения и риски

- Остаются внешние зависимости от github.com (нестабильность, HTTP 429) — как в фазе 2.
- `RepositoryPage` добавлен сверх обязательного минимума (согласовано): он изолирует
  локаторы третьего сценария, чтобы тест не содержал сырых `$()`.
- Раннер/JVM-параметры не менялись; `-D` по-прежнему пробрасываются только явно
  из `build.gradle`.
- CDP mismatch (Chrome 158 vs devtools ≤ v153) и отсутствие SLF4J-провайдера
  остаются, на эти тесты не влияют.

## Критерий фазы 3

- Все три теста зелёные — **выполнено** (`tests=3, failures=0` с defaults и в headless).
- Семантика идентична коммиту до рефакторинга (`8fe99c3`) — **выполнено**
  (локаторы/assertions/порядок не изменились).
- Стиль Page Object согласован до реализации — **выполнено**.

---

## Фаза 4 — Allure-отчёты

Статус: **выполнено** (отчёт собирается, 3 теста со шагами `@Step`; контролируемое
падение показывает причину, failed step и вложения; результаты очищаются перед
прогоном; финальный прогон зелёный).

Цель фазы: понятный отчёт с диагностикой падений. Разделить два слоя —
JVM-адаптеры (пишут результаты) и CLI-генератор (собирает HTML), проверить
совместимость адаптера с реальными версиями JUnit 6 и Selenide, обеспечить
шаги и вложения при падении.

## Согласованные решения (до реализации)

- **Генератор:** Allure Report 2 CLI, уже установленный локально.
  `allure --version` → **2.46.2**. Не переходили на npm-пакет `allure` 3.x:
  установленный CLI совместим с форматом результатов адаптера 3.1.1, не требует
  установки нового инструмента и даёт одинаковое поведение локально и в пайплайне
  (одна и та же команда генерации).
- **Адаптер:** `io.qameta.allure:allure-jupiter:3.1.1` (совместим с JUnit 6),
  ветка `2.35.6` отклонена — по POM завязана на JUnit Jupiter 5.10.3.
- **Интеграция Selenide:** `io.qameta.allure:allure-selenide:3.1.1`.
- **Шаги:** `@io.qameta.allure.Step` с runtime-weaving через
  `-javaagent:aspectjweaver` (`org.aspectj:aspectjweaver:1.9.27`).
- **Вложения при падении:** `AllureSelenide` (`screenshots(true)`,
  `savePageSource(true)`).
- **Логи:** `org.slf4j:slf4j-simple:2.0.20` — убирает «No SLF4J providers»
  из фаз 0–1.

## Проверка совместимости (по фактическим POM с Maven Central, не по памяти)

- `allure-junit-platform:2.35.6` (через `allure-jupiter:2.35.6`) зависит от
  `junit-jupiter-api:5.10.3` и `junit-platform-launcher:1.10.3` — несовместимо
  с JUnit 6.1.3 проекта.
- `allure-junit-platform:3.1.1` (через `allure-jupiter:3.1.1`) зависит от
  `junit-jupiter-api:6.1.0` и `junit-platform-launcher:6.1.0` — совместимо
  с JUnit 6.1.3.
- `allure-selenide:3.1.1` не тянет Selenide как compile-зависимость — использует
  Selenide проекта (7.18.2) через listener.
- `allure-model:3.1.1` содержит `TestResult`, `TestResultContainer`, `Attachment`,
  `StepResult` — результаты пишутся в legacy-формат Allure 2, который читает
  Report 2 CLI 2.46.2.

`allure-jupiter` в актуальном репозитории — именно `allure-jupiter`
(артефакта `allure-junit5` для новых версий нет).

## Что сделано

### `build.gradle`
- Добавлены тестовые зависимости:
  ```groovy
  testImplementation(
          "com.codeborne:selenide:7.18.2",
          "org.junit.jupiter:junit-jupiter:6.1.3",
          "io.qameta.allure:allure-jupiter:3.1.1",
          "io.qameta.allure:allure-selenide:3.1.1")
  testRuntimeOnly "org.slf4j:slf4j-simple:2.0.20"
  ```
- Отдельная конфигурация для AspectJ-агента (jar резолвится явно, без поиска
  по имени файла):
  ```groovy
  configurations {
      allureAspectjweaver
  }
  dependencies {
      allureAspectjweaver "org.aspectj:aspectjweaver:1.9.27"
  }
  ```
- В блоке `test {}`:
  - каталог результатов: `systemProperty "allure.results.directory",
    layout.buildDirectory.dir("allure-results").get().asFile.absolutePath`;
  - агент для `@Step`: `jvmArgs "-javaagent:${configurations.allureAspectjweaver.asPath}"`;
  - очистка перед прогоном:
    ```groovy
    doFirst {
        delete layout.buildDirectory.dir("allure-results").get().asFile
    }
    ```
- Проброс `-D` (`baseUrl`, `browser`, `browserSize`, `headless`) не изменён.

### `src/test/java/tests/TestBase.java`
- Подключён listener Allure в `@BeforeAll static`:
  ```java
  SelenideLogger.addListener("AllureSelenide",
          new AllureSelenide().screenshots(true).savePageSource(true));
  ```
- Lifecycle Selenide (`@BeforeEach` настройка, `@AfterEach closeWebDriver()`)
  не изменён.

### Page Object — шаги `@Step`
На action- и should-методах проставлен `@io.qameta.allure.Step` с именами
действий пользователя:
- `SearchPage`: `@Step("Открыть страницу поиска GitHub") open()`,
  `@Step("Найти запрос: {query}") searchFor(query)`.
- `SearchResultsPage`: `@Step("Проверить, что в результатах есть: {expectedText}")`,
  `@Step("Проверить пустое состояние выдачи")`,
  `@Step("Открыть репозиторий: {href}")`.
- `RepositoryPage`: `@Step("Проверить название репозитория: {name}")`,
  `@Step("Проверить канонический URL: {url}")`.
- Локаторы, assertions и порядок проверок не изменились (фаза 3 сохранена).

### `.gitignore`
- Добавлены `allure-results/`, `allure-report/`, `.idea/`, `*.iml`
  (в дополнение к `.gradle/`, `build/`).

## Команды и фактический результат

Все прогоны через wrapper; результаты — в `build/allure-results`,
отчёт — через установленный CLI.

### Прогон тестов
```
.\gradlew.bat test --console=plain --rerun-tasks
```
XML-отчёт `build/test-results/test/TEST-tests.SearchTests.xml`:
```xml
<testsuite name="tests.SearchTests" tests="3" skipped="0" failures="0" errors="0"
           timestamp="2026-11-29T18:44:20" hostname="ANN-PC" time="7.278">
  <testcase name="searchWithImpossibleStarsFilterShowsEmptyStateTest()" classname="tests.SearchTests" time="2.785"/>
  <testcase name="successfulSearchTest()" classname="tests.SearchTests" time="1.685"/>
  <testcase name="searchAndOpenRepositoryTest()" classname="tests.SearchTests" time="2.736"/>
</testsuite>
```
Итог: **3 теста, 0 skipped, 0 failures, 0 errors**. `SLF4J: No providers` больше
не выводится (провайдер `slf4j-simple` подключён).

### Наличие результатов Allure и шагов
- В `build/allure-results` — **3** файла `*-result.json` (по одному на тест).
- В `result.json` теста присутствуют шаги `@Step`, например для empty-state:
  `Открыть страницу поиска GitHub` → `Найти запрос: stars:<0`
  (`parameters: query=stars:<0`) → `Проверить пустое состояние выдачи`,
  внутри — шаги Selenide (`$("[aria-label='Search GitHub']") set value(...)`,
  `press enter()`, `should have(text ...)`). Значит, runtime-weaving
  `@Step` через `-javaagent:aspectjweaver` работает.

### Генерация отчёта
```
cmd.exe /c "allure generate build/allure-results -c -o build/allure-report --name GettingStartedJava"
Report successfully generated to build\allure-report
```
Сводка `build/allure-report/widgets/summary.json`:
```json
{"reportName":"GettingStartedJava","statistic":{"failed":0,"broken":0,
 "skipped":0,"passed":3,"unknown":0,"total":3}}
```
Отчёт открыт в браузере через `allure open build/allure-report` (локальный
сервер; `file://` не грузит виджеты из-за CORS) — просмотрены 3 теста и шаги.

### Контролируемое падение
- Временно сломан assertion в `successfulSearchTest`:
  `shouldHaveResult("THIS_MUST_NOT_EXIST_123")`.
- Прогон одного теста, затем:
  ```
  cmd.exe /c "allure generate build/allure-results -c -o build/allure-report-fail --name FailRun"
  ```
  Сводка: `{"failed":1,"broken":0,"skipped":0,"passed":0,"total":1}`.
- В `result.json` зафиксированы:
  - `statusDetails.message` с причиной (ожидался текст
    `THIS_MUST_NOT_EXIST_123`, фактическое содержимое списка результатов);
  - **failed step** `Проверить, что в результатах есть: ...` со статусом `failed`;
  - вложения (`attachments`):
    `{"name":"Screenshot","type":"image/png",...}`,
    `{"name":"Page source","type":"text/html",...}`.
- Assertion восстановлен в исходный (`QA.GURU`).

### Очистка результатов
- После финального прогона в `build/allure-results` ровно **3** файла
  `*-result.json` (а не накопленные от предыдущих прогонов) — очистка в
  `test.doFirst` работает.

### Финальный прогон
```
.\gradlew.bat test --console=plain --rerun-tasks
```
`build/test-results/test/TEST-tests.SearchTests.xml`: **tests=3 failures=0 errors=0**;
в `build/allure-results` — 3 результата.

## Ограничения и риски

- **Генератор — Report 2 CLI 2.46.2**, а адаптер — ветка 3.1.1. Это рабочая
  связка (адаптер 3.x пишет результаты в формате Allure 2), но версии слоёв
  разные и это нужно держать в голове: не «обновлять» генератор и адаптер
  произвольным образом.
- **`@Step` без агента молча не работает.** Агент подключается через
  `-javaagent:aspectjweaver` из отдельной конфигурации `allureAspectjweaver`;
  если шаги исчезли из отчёта — проверять в первую очередь подключение агента.
- **Вложения при падении** (`screenshot` + `page source`) пишутся через
  `AllureSelenide`; при отключении listener диагностика падений деградирует.
- **Внешняя зависимость от github.com** (нестабильность, HTTP 429) — как
  в фазах 2–3.
- **CDP mismatch (Chrome 158 vs devtools в Selenium 4.49.0 ≤ v153)** остаётся,
  на тесты и отчёт не влияет.
- **Открытие отчёта — через локальный сервер** (`allure open`); открытие
  `index.html` по `file://` не отображает виджеты (CORS).
- `node`/`npm` в окружении есть (v24.18.0), но npm-пакет `allure` 3.x
  сознательно не использовался — выбран установленный Report 2 CLI.

## Критерий фазы 4

- Отчёт сгенерирован и открыт в браузере — **выполнено**: 3 теста, шаги видны
  (`@Step`, weaving через aspectjweaver).
- Контролируемое падение показывает причину, failed step и вложения
  (screenshot + page source) — **выполнено**; assertion восстановлен.
- Старые результаты не смешиваются с новым прогоном (очистка `allure-results`) —
  **выполнено** (ровно 3 файла результата после прогона).
- Финальный прогон зелёный — **выполнено** (`tests=3, failures=0, errors=0`).

---

## Фаза 5 — GitHub Actions

Статус: **выполнено** (реальный CI на hosted runner: success зелёный;
контролируемое падение и ошибка сборки дают корректные статусы и артефакты;
временные ветки удалены).

Цель фазы: воспроизводимый CI на hosted runner без Selenoid — явная подготовка
Java/браузера/драйвера/CLI отчёта, закреплённые Actions, сохранение диагностики
при падении, отделение ошибки компиляции от падения тестов.

## Согласованные решения (до реализации)

- **Способ аутентификации:** установлен GitHub CLI 2.106.0 (`winget`),
  вход `gh auth login` (аккаунт `NCh11`, scopes `repo`, `workflow`),
  `gh auth setup-git` — push по HTTPS.
- **Push только в `dev_phases`** (рабочая ветка); временные проверочные ветки
  создавались и удалялись после проверки.
- **Workflow:** `.github/workflows/ui-tests.yml`.
- **События (без привязки к именам веток):** `workflow_dispatch` (inputs),
  `push` в **любую ветку**, `pull_request` в **любую ветку**
  (без `pull_request_target`). Нигде нет хардкода конкретной ветки —
  решение работает и для `dev_phases`, и для `master`, и для новых веток.
- **Артефакты vs Pages:** изначально был выбран вариант «только артефакты».
  Затем по требованию заказчика переделано на **публикацию отчёта в GitHub
  Pages** — постоянная ссылка на актуальный отчёт
  (`https://nch11.github.io/getting-started-java/`) для удобного просмотра.
  Артефакты (JUnit XML, Allure results, готовый отчёт) сохранены как
  диагностика.
- **Pages:** включён через API (`build_type=workflow`, source = GitHub Actions),
  репозиторий public. Права `pages: write`, `id-token: write` выданы
  **только** job-у `deploy-report`, на уровне workflow — `contents: read`.
- **Переопределяемые параметры:** `baseUrl`, `browser`, `browserSize`,
  `headless`, `chromeArgs` — inputs с defaults, для push/PR те же значения.
- **Runner:** `ubuntu-24.04` (закреплён, не `-latest`). `permissions: contents: read`.

## Что сделано

### `build.gradle` / `TestBase`
- В список пробрасываемых в тестовую JVM `-D` добавлен `chromeArgs`:
  ```groovy
  ["baseUrl", "browser", "browserSize", "headless", "chromeArgs"].each { key -> ... }
  ```
- В `TestBase` (при наличии `chromeArgs`) аргументы применяются через
  `ChromeOptions` + `Configuration.browserCapabilities`; несколько аргументов
  разделяются запятой/точкой с запятой. Локально параметр не задаётся.

### `.github/workflows/ui-tests.yml`
- Триггеры (без привязки к именам веток): `workflow_dispatch` (5 inputs),
  `push` в **любую ветку**, `pull_request` в **любую ветку**.
- `permissions: contents: read` (минимальные; секретов нет).
- Шаги:
  - `Checkout` — `actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683` (v4.2.2, закреплён по SHA);
  - `Set up JDK 21 (Temurin)` — `actions/setup-java@b36c23c0d998641eff861008f374ee103c25ac73`
    (v4.4.0) с `cache: gradle`;
  - `Install Google Chrome (stable)` — **явная** установка из официального
    репозитория Google (`google-chrome-stable`), версия печатается в лог;
  - `Install Allure CLI 2.46.2` — `npm install -g allure-commandline@2.46.2`
    (версия закреплена, не `latest`);
  - `Run UI tests` — `./gradlew test --no-daemon --rerun-tasks` с явными `-D`
    (без ретраев и `continue-on-error`);
  - `Show browser/driver versions` (`if: always()`) — диагностика CDP/драйвера;
  - `Upload JUnit XML`, `Upload Allure results` (`if: always()`) —
    `actions/upload-artifact@6f51ac03b9356f520e9adb1b1b7802705f340c2b` (v4.5.0);
  - `Generate Allure report` (`if: always()`, `id: report`) — генерирует отчёт
    **только** при наличии `build/allure-results/*-result.json`; результат
    пишется в `outputs.generated` (`true`/`false`). Иначе сообщает
    «No Allure result files found… report is NOT generated»;
  - `Upload Allure report (artifact)` — только при `steps.report.outputs.generated == 'true'`,
    иначе шаг `skipped`;
  - `outputs.report_generated` job-а `ui-tests` — передаётся в job деплоя.

### Публикация отчёта в GitHub Pages (job `deploy-report`)
- Деплой **не завязан на имя ветки**: отчёт публикуется на **любой** push
  (включая `master` и новые ветки) и на ручной dispatch. Это осознанное
  решение — после пуша ветки в `master` и при работе с новыми ветками
  цепочка продолжает работать без правок.
- Отдельный job `deploy-report` (`needs: ui-tests`) с условием:
  `always() && needs.ui-tests.outputs.report_generated == 'true'
  && github.event_name != 'pull_request'`.
  - деплой **не** выполняется для `pull_request` — только защита от публикации
    кода из fork-PR (ограничение по событию, **не** по имени ветки);
  - деплой **не** выполняется, если отчёт не собран (ошибка сборки/нет результатов);
  - деплой выполняется даже при падении тестов, если отчёт собран
    (актуальный отчёт с падениями доступен по ссылке).
  - ссылка на опубликованный отчёт всегда указывает на **последний** деплой
    (последний push/ручной запуск в любой ветке).
- `permissions` job-а: `pages: write`, `id-token: write`, `contents: read`.
- `environment: github-pages` (url берётся из `steps.deployment.outputs.page_url`).
- `concurrency: { group: pages, cancel-in-progress: false }` — деплои не идут
  параллельно.
- Шаги (Actions закреплены по SHA):
  - `actions/download-artifact@d3f86a106a0bac45b974a628896c90dbdf5c8093` (v4.3.0) —
    скачивает `allure-report` в `./_site`;
  - `actions/configure-pages@983d7736d9b0ae728b81ab479565c72886d7745b` (v5.0.0);
  - `actions/upload-pages-artifact@56afc609e74202658d3ffba0e8f6dda462b719fa` (v3.0.1);
  - `actions/deploy-pages@d6db90164ac5ed86f2b6aed7e0febac5b3c0c03e` (v4.0.5).

#### Ссылка на отчёт
- Публичный URL: **https://nch11.github.io/getting-started-java/** —
  всегда показывает отчёт последнего деплоя (последний push/ручной dispatch
  в **любой** ветке). Для `pull_request` деплой не выполняется, ссылка
  остаётся на последнем успешном деплое.

### `gradlew` — права исполнения
- `gradlew` был закоммичен с режимом `100644` → в Linux CI `Permission denied`.
- Исправлено: `git update-index --chmod=+x gradlew` → режим `100755`.

## Команды и фактический результат (реальный GitHub CI)

Репозиторий: `NCh11/getting-started-java`, ветка `dev_phases`.

### Зелёный прогон (push)
- Run: **46306547868** — статус **✓ success** (job 1m28s).
- Версии в CI из логов: JDK **21.0.13** (Temurin), **Google Chrome 158.0.8127.88**,
  **Allure CLI 2.46.2**.
- Артефакты созданы: `junit-xml` (2133 B), `allure-results` (3335 B),
  `allure-report` (1146418 B).
- JUnit XML из артефакта:
  ```xml
  <testsuite name="tests.SearchTests" tests="3" skipped="0" failures="0" errors="0"
             timestamp="2026-11-29T20:28:06" hostname="ip-10-0-130-0" time="8.925">
    <testcase name="searchWithImpossibleStarsFilterShowsEmptyStateTest()" .../>
    <testcase name="successfulSearchTest()" .../>
    <testcase name="searchAndOpenRepositoryTest()" .../>
  </testsuite>
  ```
  Итог: **tests=3, failures=0, errors=0** — зелёный.

### Контролируемое падение (workflow_dispatch на временной ветке)
- Временно сломан assertion (`shouldHaveResult("THIS_MUST_NOT_EXIST_123")`).
- Run: **46307164722** — статус **X failure** (job 1m38s, `Run UI tests` exit 1).
- Артефакты сохранены несмотря на падение: `junit-xml`, `allure-results`,
  `allure-report`.
- JUnit XML: `tests=3 skipped=0 failures=1 errors=0`, `<failure
  type="com.codeborne.selenide.ex.ElementShould">` с фактическим текстом выдачи,
  `Screenshot` и `Page source` во вложениях.
- Allure results: `successfulSearchTest() => failed`, остальные `passed`.
- `allure-report` summary: `{"failed":1,"passed":2,"total":3}`.
- Job остался **failure** (падение не маскируется).

### Ошибка сборки (workflow_dispatch на временной ветке)
- Временно добавлен вызов несуществующего метода → ошибка компиляции.
- Run: **46307564612** — статус **X failure** (`Run UI tests` exit 1,
  `error: cannot find symbol`).
- Артефакты JUnit/Allure **не найдены** (`No files were found…`),
  `Generate Allure report` вывел «No Allure result files found (compilation
  error or tests did not run); report is NOT generated», `Upload Allure report`
  — **skipped**.
- Отделение ошибки компиляции от падения тестов подтверждено: «0 тестов» не
  считается успехом, отчёт не генерируется, job — failure.

### Публикация отчёта в GitHub Pages (реальные запуски)
- Включён Pages (`build_type=workflow`), URL:
  **https://nch11.github.io/getting-started-java/**.
- Первый деплой упал: `Branch "dev_phases" is not allowed to deploy to
  github-pages due to environment protection rules` — у environment
  `github-pages` была включена политика `custom_branch_policies` без
  разрешённых веток.
- Исправлено без завязки на имена веток: добавлена branch policy с паттерном
  `*` (все ветки), политика `master` удалена. Осталась ровно одна политика `*`:
  `deployment-branch-policies: [{ "name": "*", "type": "branch" }]`
  (API: `POST .../environments/github-pages/deployment-branch-policies
  -f name="*" -f type="branch"`).
- Замечание по API: `protected_branches=false` + `custom_branch_policies=false`
  GitHub отклоняет (422, «cannot have the same value»); корректный способ
  «разрешить всё» — `custom_branch_policies=true` с паттерном `*`.
- Промежуточные запуски падали только на шаге `Deploy to GitHub Pages` с
  транзиентными инфра-ошибками GitHub (`No artifacts named "github-pages"…
  `, `Fetching artifact metadata failed…`, дубль артефакта после `run rerun`).
  Это не ошибка конфигурации: `Upload Pages artifact` завершался успешно
  (artifact `github-pages` ~1.13 MB), githubstatus.com показывал
  «All Systems Operational». Дубль артефакта возникает из-за `rerun` —
  деплой нужно перезапускать **новым run**, а не rerun.
- Успешный запуск: **46310858659** (`workflow_dispatch`), статус **✓ success**:
  - `UI tests (Selenide + Allure)` ✓ 1m29s;
  - `Deploy Allure report to Pages` ✓ 22s;
  - deployment environment `github-pages`, ref `dev_phases`.
- Проверка опубликованного отчёта (фактическая):
  `curl https://nch11.github.io/getting-started-java/` → **HTTP 200**,
  `<title>UI Tests</title>`, присутствует `meta name="allure-report-uuid"`.

### Очистка
- Временные ветки `ci-failure-check`, `ci-build-error-check` удалены локально
  и на `origin`. Рабочая ветка — только `dev_phases`; assertion восстановлен,
  временный тест удалён (`working tree clean`).

## Ограничения и риски

- **`--no-sandbox`** передаётся только в CI (`-DchromeArgs=--no-sandbox`) —
  осознанный компромисс для hosted runner (sandbox в контейнере). Локально
  параметр не задаётся. Риск: снижение изоляции браузера в CI, приемлемо для
  тестового прогона.
- **Версия Chrome в CI не закреплена** (ставится `google-chrome-stable`):
  обновление может изменить поведение. Драйвер подбирает Selenium Manager;
  шаг `Show browser/driver versions` фиксирует фактическую версию в логах.
- **CDP mismatch** между Chrome 158 и devtools в Selenium 4.49.0 (≤ v153)
  унаследован из фаз 0–4; на тесты не влияет, контролируется по логам.
- **Внешняя зависимость от github.com** (нестабильность, HTTP 429) — прогоны
  идут в реальный сайт; ретраи не используются.
- **Node.js 20 deprecation** в аннотациях GitHub — Actions закреплены по SHA,
  это предупреждение платформы, не ошибка.
- **Кэш Gradle** в CI может отвечать 400 (наблюдалось) — не влияет на результат,
  кэш пересобирается; не маскирует падения.
- **Артефакт chromedriver** в `$HOME/.cache/selenium` может отсутствовать в шаге
  диагностики (Selenium Manager кэширует иначе) — версия Chrome фиксируется,
  версия драйвера видна в логах Selenium при необходимости.
- **Деплой в Pages — «побеждает последний push»**: ссылка всегда показывает
  отчёт последнего деплоя в любой ветке. Параллельные деплои исключены
  `concurrency: { group: pages, cancel-in-progress: false }`.
- **Транзиентные сбои Pages/Actions** возможны (`artifact metadata failed`,
  `No artifacts named github-pages`); лечится **новым запуском** workflow,
  а не `rerun` (rerun создаёт дубль артефакта `github-pages`).
- **Права**: `pages: write` и `id-token: write` выданы только job-у
  `deploy-report`; на уровне workflow — `contents: read`. Деплой исключён для
  `pull_request` (код из fork-PR не публикуется).

## Критерий фазы 5

- Реальный запуск в GitHub — **success** — **выполнено** (run 46306547868,
  tests=3, failures=0, все артефакты).
- Контролируемое падение показывает правильный статус и артефакты —
  **выполнено** (run 46307164722 failure, JUnit failures=1, Allure failed=1,
  отчёт собран).
- Ошибка сборки показывает правильный статус и отсутствие отчёта —
  **выполнено** (run 46307564612 failure, результатов нет, отчёт не генерируется).
- Временные ветки удалены после проверки — **выполнено**.
- Actions закреплены по SHA, permissions минимальные, секретов нет —
  **выполнено**.
- Allure-отчёт публикуется в GitHub Pages и доступен по постоянной ссылке
  **https://nch11.github.io/getting-started-java/** — **выполнено**
  (run 46310858659 success, HTTP 200, отчёт с `allure-report-uuid`).
- Деплой не завязан на имя ветки (политика `*`, условие по событию) и
  работает для `master` и новых веток — **выполнено**.

---

## Фаза 6 — Telegram-уведомления

Статус: **выполнено** (уведомления реально отправлены в Telegram: success и
контролируемое падение; job при падении тестов остаётся failure; секреты не
логируются; временная ветка удалена).

Цель фазы: информативное сообщение о результатах прогона — проект, CI,
branch/commit, статус, passed/failed/skipped, ссылка на запуск. Статистика —
только из JUnit XML, не из внутренних файлов Allure-отчёта.

## Согласованные решения (до реализации)

- **CI:** GitHub Actions; уведомление — шаг внутри существующего job `ui-tests`
  (отдельный `workflow_run`-workflow не заводили).
- **Исходы:** только **успех** и **падение тестов** (есть JUnit XML и `tests > 0`).
  **Отмена — не уведомляется** (по требованию). Нет XML / битый XML / 0 тестов
  (ошибка сборки или тесты не запускались) — уведомление **не отправляется**.
- **Язык:** Python 3, только stdlib (`urllib.request`, `xml.etree.ElementTree`,
  `json`, `argparse`), без внешних зависимостей.
- **Secrets:** `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID` — только из secrets.
- **Нет secrets:** скрипт логирует `Secrets not set; skip notification`
  и завершается `exit 0` (fork-PR без секретов не падает).
- **Сообщение:** plain text (без `parse_mode`) — не нужен escaping `_`/`*`.
- **Ошибка доставки:** код возврата скрипта отвечает только за уведомление;
  исходный статус тестов не маскируется. Если тесты упали — job уже failure;
  если тесты прошли, а уведомление не ушло — job становится failure.

## Что сделано

### `scripts/notify_telegram.py`
- `discover_xml(dir)` — отсортированный список `*.xml` в
  `build/test-results/test` (пустой каталог → `[]`).
- `parse_junit_files(paths)` — суммирует **только верхнеуровневые**
  `<testsuite>` (корень `testsuite` или дети `testsuites`); вложенные `testsuite`
  не дублируются. Учитывает `tests`, `failures`, `errors`, `skipped`;
  `passed = tests - failures - errors - skipped`.
  - битый/нечитаемый XML → `None` (уведомление не отправляется);
  - несколько XML-файлов суммируются.
- `Stats.status` → `FAILURE` при `failures>0` или `errors>0`, иначе `SUCCESS`.
- `build_message(stats, ctx)` — plain-text: `GitHub Actions: <repo>`,
  `Branch`, `Commit` (короткий SHA), `Result`, строка `Tests: N | passed |
  failed | errors | skipped`, ссылка `Run: <server>/<repo>/actions/runs/<id>`.
- `send_message(...)` — POST в `https://api.telegram.org/bot<token>/sendMessage`
  (`chat_id` + `text`, timeout 10 c по умолчанию); проверка **HTTP 200** и
  `ok == true`. Ошибки (`HTTPError`, `URLError`, timeout, невалидный JSON,
  `ok!=true`) → `DeliveryError` с **безопасным** текстом (URL с токеном и тело
  ответа не логируются).
- `main(...)` — порядок: нет XML → skip (exit 0); битый XML → skip (exit 0);
  `tests == 0` → skip (exit 0); нет secrets → skip (exit 0); иначе отправка;
  успех → exit 0, ошибка доставки → exit 1.

### `.github/workflows/ui-tests.yml`
- В конец job `ui-tests`, после шагов с артефактами, добавлен шаг:
  ```yaml
  - name: Notify Telegram
    if: always()
    run: python3 scripts/notify_telegram.py
    env:
      TELEGRAM_BOT_TOKEN: ${{ secrets.TELEGRAM_BOT_TOKEN }}
      TELEGRAM_CHAT_ID: ${{ secrets.TELEGRAM_CHAT_ID }}
      GITHUB_REPOSITORY: ${{ github.repository }}
      GITHUB_REF_NAME: ${{ github.ref_name }}
      GITHUB_SHA: ${{ github.sha }}
      GITHUB_RUN_ID: ${{ github.run_id }}
      GITHUB_SERVER_URL: ${{ github.server_url }}
  ```
- `if: always()` — шаг выполняется и при падении тестов; `if` по событию
  отмены не добавляли (отмена не уведомляется).

## Проверка до реальной отправки (mock HTTP + fixtures)

Локально проверены все сценарии домашки с mock-сервером на `http.server`.
Итог прогона: **18 тестов, `OK`** (`Ran 18 tests in 5.088s`). Покрытие:
success, failure, error, skipped, отсутствующий XML, битый XML, ошибка до
тестов (нет XML), нет секретов, HTTP-ошибка (500), `ok=false`, timeout,
«исходный failure сохраняется при ошибке уведомления», суммирование
нескольких XML, игнор вложенных `testsuite`, проверка полей сообщения.

По согласованию с заказчиком временные файлы mock-проверки (тест-скрипт и
fixtures) после подтверждения успеха удалены из репозитория — в коммит фазы 6
вошли только сам скрипт и шаг workflow.

## Команды и фактический результат (реальный GitHub CI)

Репозиторий: `NCh11/getting-started-java`, ветка `dev_phases`, коммит `b625b54`.

### Успешный прогон (push)
- Run: **46593752350** — статус **✓ success**.
- Шаг `Notify Telegram` выполнен, в логе:
  `[notify_telegram] Telegram notification sent (status=SUCCESS)`.
- Секреты в логе замаскированы: `TELEGRAM_BOT_TOKEN: ***`,
  `TELEGRAM_CHAT_ID: ***` (значения не раскрываются).
- Сообщение в Telegram фактически получено (branch `dev_phases`, commit
  `b625b54`, status `SUCCESS`, passed/failed/skipped, ссылка на run).

### Контролируемое падение (временная ветка)
- Ветка `ci-telegram-failure-check`, временно сломан assertion
  (`shouldHaveResult("THIS_MUST_NOT_EXIST_123")`).
- Run: **46594390651** — статус **X failure** (падение теста).
- Шаг `Notify Telegram` выполнен, в логе:
  `[notify_telegram] Telegram notification sent (status=FAILURE)`.
- Job остался **failure** — исходный failure тестов не замаскирован ошибкой/
  фактом уведомления.
- Сообщение со статусом `FAILURE` фактически получено.

### Очистка
- Временная ветка `ci-telegram-failure-check` удалена локально (`git branch -D`)
  и на `origin` (`git push origin --delete`).
- Assertion восстановлен в исходный (`QA.GURU`), рабочее дерево чистое
  (`working tree clean`), HEAD — `b625b54` на `dev_phases`.

### Диагностика при настройке бота (404/401)
- 404 при `getUpdates`/`getMe` — лишний символ `%` в URL между `bot` и
  токеном (ломает путь). Токен получен заново копированием из @BotFather.
- 401 — неверный/искажённый токен (путь распознан, токен недействителен).
  После чистого копирования `getMe` вернул `ok:true`, `chat_id` получен через
  `getUpdates`, оба секрета добавлены в GitHub Secrets.

## Ограничения и риски

- **Только success/failure тестов.** Отмена workflow и ошибка сборки/отсутствие
  результатов не уведомляются (осознанное решение). Отмена также не
  гарантирует запуск `if: always()`-шагов в GitHub.
- **Уведомление внутри job `ui-tests`.** Если упадёт сам шаг `Notify Telegram`
  (ошибка доставки), job станет failure — это намеренно: ошибка уведомления
  не скрывается.
- **Секреты недоступны для fork-PR** (по политике GitHub) — там уведомление
  пропускается (`Secrets not set`), это ожидаемо.
- **mock-тесты и fixtures удалены** из репозитория по согласованию; повторная
  проверка логики без реальной отправки в будущем потребует заново поднять
  локальный mock (поведение скрипта при этом не изменилось).
- **Внешняя зависимость от Telegram API** (сеть, timeout, HTTP 200/`ok`):
  ошибка доставки видна как failure шага и не маскирует статус тестов.
- **Внешняя зависимость от github.com** в тестах сохраняется (HTTP 429 и пр.),
  как в фазах 2–5.

## Критерий фазы 6

- Проверка без реальной отправки (fixtures + mock HTTP) по всем сценариям —
  **выполнено** (18 тестов, `OK`; временные файлы после согласования удалены).
- Реальная отправка success: сообщение доставлено, `status=SUCCESS` —
  **выполнено** (run 46593752350).
- Контролируемое падение: сообщение `status=FAILURE`, job — failure, исходный
  failure не замаскирован — **выполнено** (run 46594390651).
- Секреты только из secrets, в логах замаскированы — **выполнено**.
- Временная ветка удалена, assertion восстановлен — **выполнено**.

---

## Фаза 7 — Jenkins Pipeline

Статус: **выполнено** (проверено на реальном Jenkins: зелёный прогон —
SUCCESS, падение assertion — UNSTABLE, ошибка компиляции — FAILURE после
исправления бага с устаревшими результатами; диагностика при падениях
сохраняется).

Цель фазы: те же тесты и отчёт на Jenkins — `Jenkinsfile` с теми же командами
wrapper и генерации отчёта, что локально и в GitHub Actions, публикация
JUnit XML, сохранение диагностики при падениях, корректные статусы
FAILURE/UNSTABLE.

## Окружение

- **Jenkins:** для сквозной проверки поднят **локальный** Jenkins в Docker
  (образ на базе `jenkins/jenkins:lts-jdk21` + Node.js 20 + `google-chrome-stable`
  + плагины Pipeline/JUnit/Timestamps/Git/Configuration-as-Code). Это внешний
  по отношению к репозиторию стенд — Docker-файлы и скрипты запуска в git
  **не коммитились** (использовались только локально).
- **Агент:** Linux (контейнер) + `sh`, работа под `root` (uid=0) — проверен
  именно «root-агент», для которого нужен `--no-sandbox`; JDK 21 (launcher),
  toolchain 21 берётся из образа; системный `google-chrome-stable` (драйвер
  подбирает Selenium Manager); `node`/`npm` для `allure-commandline`.
- **Сетевой доступ агента:** GitHub, `services.gradle.org`, Maven Central,
  CfT (Chrome for Testing) для Selenium Manager.
- **Инструменты Jenkins:** стандартные плагины Pipeline, JUnit, Timestamps
  (используются в `Jenkinsfile`).
- **Job:** Pipeline из SCM. Для локальной проверки без пуша репозиторий
  монтировался в контейнер, job брал SCM `file:///src/.git` (ветка
  `dev_phases`, Script Path — `Jenkinsfile`). В боевом варианте достаточно
  указать URL `https://github.com/NCh11/getting-started-java.git`.
- **Изоляция от глобального Jenkins/агента:** пайплайн **не меняет** общее
  окружение и другие сборки: Allure CLI ставится локально в
  `build/allure-cli` (npm `--prefix`, без `-g`), кэш драйверов Selenium
  изолирован в `build/se-cache` через `SE_CACHE_PATH` (официальная переменная
  Selenium Manager, см. документацию). Общий `~/.cache/selenium` не трогается.

## Согласованные решения (до реализации)

- **Файл:** `Jenkinsfile` в корне репозитория (декларативный pipeline).
- **Агент:** `agent any` — пайплайн запускается на доступном агенте Jenkins
  (требования к окружению агента перечислены в разделе «Окружение»).
- **Параметры** (аналог inputs GitHub Actions): `BASE_URL`, `BROWSER`,
  `BROWSER_SIZE`, `HEADLESS` (boolean), `CHROME_ARGS`.
  `CHROME_ARGS` по умолчанию **пусто**: `--no-sandbox` — компромисс конкретного
  runner (hosted GitHub), не переносится как универсальная настройка.
- **Способ публикации отчёта:** закреплённый CLI `allure-commandline@2.46.2`
  (как в GitHub Actions) + `archiveArtifacts`. Allure Jenkins plugin **не
  используется** — его совместимость с адаптером 3.1.1/Allure 2-форматом
  заранее не предполагается; CLI даёт идентичное локальному поведение.
- **Семантика статусов:**
  - тесты реально запускались и есть JUnit XML + Allure results, но упали
    assertions → **UNSTABLE** (жёлтый);
  - ошибка компиляции / тесты не запускались / нет результатов →
    **FAILURE** (красный), отчёт не генерируется, «0 тестов» успехом не считается.
- **Telegram:** Jenkins уведомления в Telegram **не отправляет** — уведомления
  остаются только в GitHub Actions (фаза 6).

## Что сделано

### `Jenkinsfile` (декларативный pipeline)

- `options`: `timestamps()`, `buildDiscarder(numToKeepStr: '20')`,
  `timeout(time: 30, unit: 'MINUTES')`.
- `parameters`: указанные выше 5 параметров (`BASE_URL`, `BROWSER`,
  `BROWSER_SIZE`, `HEADLESS`, `CHROME_ARGS`).
- `stages`:
  1. `Checkout` — `checkout scm`;
  2. `Print versions` — печать `uid`/user, `java -version`,
     `./gradlew --version`, `node`, `npm`, `google-chrome`/`chromium`
     (диагностика; версии не предполагаются). По `uid` видно, root ли агент;
  3. `Install Allure CLI` — установка **локально в workspace**
     (`npm install --prefix "$WORKSPACE/build/allure-cli" allure-commandline@2.46.2`,
     без `-g`). Если нужная версия уже лежит в `build/allure-cli` — установка
     пропускается. Глобальный агент и другие сборки не затрагиваются
     (никакого `/opt/node/bin/allure`, никакого `EEXIST`);
  4. `Verify browser` — вычисляет `EFFECTIVE_CHROME_ARGS`: берёт `CHROME_ARGS`
     и **только если `id -u` == 0**, добавляет `--no-sandbox` (иначе Chrome под
     root не стартует; флаг в логах). Дополнительно best-effort прогревает
     изолированный кэш `build/se-cache` (`selenium-manager --browser chrome`)
     и, если Chrome уже в кэше, делает дымовой запуск (`--headless=new
     --dump-dom about:blank`) — доказательство, что браузер стартует;
  5. `Run UI tests` — `chmod +x gradlew || true` (страховка execute-bit),
     изоляция кэша драйверов Selenium в `build/se-cache` через
     `SE_CACHE_PATH` (кэш **не очищается**: Selenium Manager переиспользует
     уже скачанные Chrome/драйвер; общий `~/.cache/selenium` агента не
     трогается), `chmod +x` на найденный `chromedriver`, **очистка старых
     результатов** (`rm -rf build/test-results build/allure-results
     build/allure-report` — чтобы ошибка компиляции не подхватила результаты
     прошлого прогона), затем `./gradlew test --no-daemon --console=plain
     --rerun-tasks` с теми же `-D` (`baseUrl`, `browser`, `browserSize`,
     `headless`, `chromeargs=EFFECTIVE_CHROME_ARGS`); код возврата
     захватывается (`returnStatus: true`), наличие результатов проверяется
     по **файлам** (`ls build/test-results/test/*.xml`,
     `ls build/allure-results/*-result.json`), затем различаются падение
     тестов (→ `unstable(...)`: жёлтыми становятся и стадия, и сборка) и
     ошибка сборки/отсутствие результатов (→ `error`, статус `FAILURE`).
     Важно: `currentBuild.result='UNSTABLE'` красит только сборку и
     оставляет стадию зелёной — поэтому используется `unstable()`;
  6. `Generate Allure report` — `when { expression { env.HAS_ALLURE_RESULTS == 'true' } }`,
     команда `"$WORKSPACE/build/allure-cli/node_modules/.bin/allure" generate build/allure-results -c -o build/allure-report --name "UI Tests"`.
- `post`:
  - `always`: `junit allowEmptyResults: true, testResults: 'build/test-results/test/*.xml'`;
    `archiveArtifacts` для `allure-results`/`allure-report`/`test-results`;
  - `unstable`/`failure`/`success` — диагностические `echo`.
- Ретраи и `continue-on-error` отсутствуют — падение не маскируется.
- **Telegram в Jenkins не отправляется** (в `Jenkinsfile` нет шага уведомления
  и credentials Telegram).

## Проверка

### Статическая проверка синтаксиса Jenkinsfile

Парсер не требует доступности Jenkins: проверяется только Groovy-синтаксис
`Jenkinsfile` (корректность DSL-семантики подтверждается запуском пайплайна).

- `groovy` CLI в системе нет; использован встроенный Groovy 3.0.22 из
  дистрибутива Gradle 8.10.2 (`lib/groovy-*.jar`) + временный скрипт,
  парсящий `Jenkinsfile` через `org.codehaus.groovy.control.CompilationUnit`
  до фазы `Phases.CONVERSION` (парсинг в AST, без выполнения DSL).
- Положительный результат: `PARSE OK: Jenkinsfile is syntactically valid Groovy`.
- **Негативный контроль** (доказательство, что проверка не «всегда OK»):
  временно подставлен заведомо битый Jenkinsfile →
  `PARSE FAIL: MultipleCompilationErrorsException: Unexpected input: '{'`;
  исходный файл восстановлен, повторный прогон → `PARSE OK`.
- Временные файлы проверки удалены; в изменениях фазы 7 — `Jenkinsfile`
  и этот раздел документации (скрипт `scripts/notify_telegram.py` не меняется
  относительно фазы 6; Docker-стенд локальный, в git не попал).

### Untouched GitHub-уведомления (фаза 6)

Скрипт `scripts/notify_telegram.py` не изменялся относительно фазы 6 и
по-прежнему формирует сообщения только для GitHub Actions
(`GitHub Actions: <repo>` … `Result` … `Run: …/actions/runs/…`). В Jenkins
уведомления не отправляются.

## Команды и фактический результат

| Проверка | Команда | Результат |
|---|---|---|
| Синтаксис Jenkinsfile | парсинг Groovy 3.0.22 (`Phases.CONVERSION`) | `PARSE OK` |
| Негативный контроль | тот же парсер на битом файле | `PARSE FAIL` (ожидаемо) |

### Прогоны на Jenkins (итерации)

**Итерация 1 — FAILURE (проблема установки Allure).** Стадия `Install Allure CLI`
падала: `npm install -g allure-commandline` возвращал `EEXIST` — файл
`/opt/node/bin/allure` уже существовал на агенте. Это ломало и
`Generate Allure report`.

**Итерация 2 — UNSTABLE, все 3 теста `broken`.** После правки установки сборка
пошла дальше, но все 3 теста в Allure — `broken` (не `failed`), т.е. **исключения**,
а не провал assertions; прогон был очень долгим. Причина из `statusDetails`:

```
org.openqa.selenium.SessionNotCreatedException: Could not start a new session.
Cannot run program "/root/.cache/selenium/chromedriver/linux64/158.0.8127.88/chromedriver":
Exec failed, error: 2 (No such file or directory)
```

То есть Selenium Manager взял «подсказку» о chromedriver из общего кэша
`/root/.cache/selenium`, но самого файла там нет (битый/недокачанный кэш) —
браузер не стартует. Тот же код в GitHub Actions зелёный (там чистый runner).

**Исправления в `Jenkinsfile` (итерация 3):**
- Allure ставится **локально в workspace** (`npm --prefix build/allure-cli`, без `-g`) —
  глобальное окружение агента не меняется;
- кэш драйверов Selenium **изолирован** в `build/se-cache` через `SE_CACHE_PATH`
  (официальная переменная Selenium Manager); перед прогоном чистится только
  кэш сборки, общий `~/.cache/selenium` не трогается;
- `chmod +x gradlew || true` — страховка execute-bit.

**Итерация 4 — диагностика WebDriver.** Стадия `Diagnose WebDriver` показала:
- `chromedriver` **не в PATH** и **Chrome в системе не установлен**;
- CfT доступен (`known-good-versions: HTTP 200`; `storage.googleapis: 403` —
  норма для листинга каталога, файлы качаются);
- `selenium-manager --debug` успешно **скачал Chrome for Testing и chromedriver**
  в изолированный кэш: `chrome 158.0.8127.88 … at build/se-cache/chrome/…`,
  `chromedriver 158.0.8127.88 already in the cache`,
  `Driver path: …/build/se-cache/chromedriver/linux64/158.0.8127.88/chromedriver`.

**Причина `Cannot run program chromedriver: error: 2`:** в `Run UI tests`
стояло `rm -rf "$SE_CACHE_PATH"` — кэш очищался **после** того, как диагностика
его наполнила, и драйвер удалялся перед запуском тестов (а Selenium Manager
брал версию из metadata). Заодно это объясняло долгие прогоны — Chrome ~сотни МБ
качался заново.

**Фикс (итерация 5):**
- кэш `build/se-cache` **не очищаем** — Selenium Manager переиспользует уже
  скачанные Chrome/драйвер (сам управляет версиями и TTL);
- `chmod +x` на найденный `chromedriver` как страховка execute-bit;
- всё по-прежнему изолировано в workspace, общий `~/.cache/selenium` не трогаем.

**Итерация 6 — сквозная проверка на реальном Jenkins (локальный Docker).**
Для проверки без пуша поднят локальный Jenkins в Docker (см. «Окружение»),
job `ui-tests` из SCM `file:///src/.git`. Итоги прогонов:

- **Build #2 — SUCCESS.** `uid=0 user=root`, лог: `Root agent detected:
  enabling --no-sandbox for Chrome`, `Effective Chrome args: '--no-sandbox'`.
  Версии из лога: OpenJDK **21.0.13.1** (Temurin), **Google Chrome 158.0.8127.88**,
  Node **v20.20.2**, npm **10.8.2**, Allure CLI **2.46.2**. `./gradlew test`
  → `BUILD SUCCESSFUL`; JUnit опубликован (`total pass=3 fail=0 skip=0`);
  Allure-отчёт сгенерирован; `Finished: SUCCESS`.

- **Build #3 — UNSTABLE (падение assertion).** Временно сломан assertion
  (`shouldHaveResult("THIS_MUST_NOT_EXIST_123")`). Лог: `SearchTests >
  successfulSearchTest() FAILED` (`ElementShould`), `Gradle exit code: 1`,
  но JUnit XML и allure-results есть → `Tests ran and failed -> marking stage
  and build UNSTABLE`, Allure-отчёт всё равно сгенерирован, `Finished: UNSTABLE`.
  JUnit: `pass=2 fail=1 skip=0`. Падение не замаскировано, диагностика сохранена.

- **Build #4 — обнаружен БАГ.** Тот же job, но с ошибкой компиляции
  (`thisDoesNotExist()`), после временной правки. Ожидался FAILURE, а получился
  **UNSTABLE**: старые `build/test-results/*.xml` и `build/allure-results/*.json`
  от build #3 остались в workspace (volume переживает пересборки), и проверка
  «результаты есть» приняла их за результаты нового прогона. Урок:
  «наличие файлов» ≠ «тесты только что запускались».

- **Фикс бага (в `Jenkinsfile`):** перед `./gradlew test` добавлено
  `rm -rf build/test-results build/allure-results build/allure-report`
  (чистим только результаты, кэши `se-cache`/`allure-cli` не трогаем).

- **Build #5 — FAILURE (ошибка компиляции), после фикса.** Лог:
  `> Task :compileTestJava FAILED` (`error: cannot find symbol`),
  `Gradle exit code: 1`, `ls build/test-results/.../*.xml` — пусто,
  `No test results (compilation error or tests did not run) -> FAILURE`,
  стадия `Generate Allure report` — `skipped`, `Finished: FAILURE`.
  Отчёт не генерируется, «0 тестов» успехом не считается.

По итогу все три сценария (SUCCESS / UNSTABLE / FAILURE) подтверждены
реальными прогонами, а найденный на build #4 баг исправлен и перепроверен
на build #5.

## Ограничения и риски

- **DSL-семантика проверяется реальным запуском.** Статический парсер
  подтверждает только Groovy-синтаксис; корректность stages/steps/`post`
  видна по результатам сборок на Jenkins.
- **`agent any`** — пайплайн использует доступный агент; при выделенном
  агенте достаточно заменить на `agent { label '<label>' }`.
- **Allure Jenkins plugin не используется** — генерация через закреплённый
  CLI `allure-commandline@2.46.2` (как в GitHub Actions), чтобы не зависеть
  от совместимости плагина.
- **На агенте нет системного Chrome** — Selenium Manager скачивает Chrome for
  Testing и драйвер в изолированный кэш `build/se-cache`; поэтому кэш **нельзя
  очищать** между «диагностикой» и «тестами» (это удаляло драйвер).
- **`--no-sandbox` не переносится** в Jenkins по умолчанию — параметр
  `CHROME_ARGS` пуст, включается только при необходимости на конкретном агенте
  (это компромисс конкретного runner, не универсальная настройка).
- **Telegram-уведомления в Jenkins отсутствуют** — они отправляются только
  из GitHub Actions (фаза 6); Jenkins такой шаг не содержит.
- **Изоляция окружения:** пайплайн не устанавливает плагины Jenkins и не меняет
  глобальные инструменты/кэши агента. Allure и кэш Selenium живут в workspace
  сборки (`build/`), поэтому не влияют на другие пайплайны. При переезде на
  эфемерный агент эти шаги остаются корректными.
- Остальные ограничения (внешняя зависимость от github.com, CDP mismatch,
  версии Allure-слоёв) унаследованы из фаз 2–6.

## Критерий фазы 7

- `Jenkinsfile` с теми же командами wrapper и генерации отчёта, что локально
  и в GitHub Actions, согласованные параметры — **выполнено**.
- Публикация JUnit XML, сохранение диагностики при падении, отсутствие
  маскировки падения статусом — **выполнено** (в конфигурации).
- Согласовано различие FAILURE/UNSTABLE — **выполнено**.
- Способ генерации отчёта — закреплённый CLI (как в CI), без Allure Jenkins
  plugin — **выполнено**.
- Синтаксис `Jenkinsfile` проверен — **выполнено**.
- Telegram-уведомления остаются только в GitHub Actions; Jenkins их не
  отправляет — **выполнено**.
- Проверка на реальном агенте: успех (build #2), падение assertion
  (build #3 → UNSTABLE), ошибка компиляции (build #5 → FAILURE), сохранение
  диагностики — **выполнено**. По ходу проверки найден и исправлен баг с
  устаревшими результатами (build #4), фикс подтверждён на build #5.

---

## Фаза 8 — Финал — mini-review

Статус: **выполнено** (чистый checkout проходит всю цепочку; секретов и
generated artifacts в git нет; статусы CI корректны при падении тестов, ошибке
сборки, отсутствии результатов и ошибке уведомления; итог разделён на
«проверено локально / в реальном CI / осталось непроверенным». Jenkins проверялся
**на локальном инстансе в Docker**, не на боевом Jenkins).

Цель фазы: закрыть чек-лист финала из `docs/homework.md` — подтвердить
воспроизводимость с чистого checkout, гигиену репозитория и корректность
статусов сквозной цепочки, свести фактический результат в один раздел.

## Что сделано

### Гигиена репозитория
- Удалена неотслеживаемая папка `_allure_live/` (сгенерированный отчёт,
  побочный артефакт) — в git её не было.
- Удалена папка `docker/` (локальный стенд Jenkins: `docker-compose.yml`,
  `casc.yaml`, `run_job.ps1`, временные `b1.txt`, `b1tests.txt`, `run_out.txt`).
  Она никогда не отслеживалась git (исключалась локально через
  `.git/info/exclude`) — стенд был только для проверки фазы 7.
- Убрана устаревшая строка `docker/jenkins/` из `.git/info/exclude` —
  папки больше нет, локальное исключение не нужно.
- `.gitignore` не изменялся: новых записей не требуется (generated artifacts
  уже покрыты: `build/`, `.gradle/`, `allure-results/`, `allure-report/`,
  `.idea/`, `*.iml`, `__pycache__/`, `*.pyc`).

### Проверка чистого checkout
- Из текущего HEAD (`c6bb73b`, ветка `dev_phases`) выполнен `git clone .`
  во временную папку вне рабочего дерева (17 файлов, чистая копия без
  `build/`, `docker/`, `_allure_live/`).
- В чистой копии последовательно:
  - `.\gradlew.bat test --console=plain --rerun-tasks` (defaults);
  - `.\gradlew.bat test --console=plain --rerun-tasks "-Dheadless=true"`;
  - `allure generate build/allure-results -c -o build/allure-report`.
- Чистый checkout не зависит от `docker/`, `_allure_live/` и прочих
  неотслеживаемых файлов — цепочка воспроизводится целиком.
- После проверки временная копия удалена.

### Свежий локальный прогон в основном дереве
- `.\gradlew.bat test` (defaults) и `.\gradlew.bat test "-Dheadless=true"` —
  оба зелёные; `allure generate` собрал отчёт `passed=3, total=3`.

## Команды и фактический результат

### Чистый checkout (git clone из HEAD `c6bb73b`)
```
.\gradlew.bat test --console=plain --rerun-tasks
```
```xml
<testsuite name="tests.SearchTests" tests="3" skipped="0" failures="0" errors="0"
           timestamp="2026-12-01T19:27:07" hostname="ANN-PC" time="7.772">
```
Итог: **tests=3, failures=0, errors=0**.

```
.\gradlew.bat test --console=plain --rerun-tasks "-Dheadless=true"
```
```xml
<testsuite name="tests.SearchTests" tests="3" skipped="0" failures="0" errors="0"
           timestamp="2026-12-01T19:29:19" hostname="ANN-PC" time="7.533">
```
`build/allure-results/*-result.json` — 3 файла.

```
allure generate build/allure-results -c -o build/allure-report --name CleanCheckout
Report successfully generated to build\allure-report
```
```json
{"reportName":"CleanCheckout","statistic":{"failed":0,"broken":0,
 "skipped":0,"passed":3,"unknown":0,"total":3}}
```

### Основное рабочее дерево
```
.\gradlew.bat test --console=plain --rerun-tasks
```
```xml
<testsuite name="tests.SearchTests" tests="3" skipped="0" failures="0" errors="0"
           timestamp="2026-12-01T19:30:55" hostname="ANN-PC" time="7.356">
```
```
.\gradlew.bat test --console=plain --rerun-tasks "-Dheadless=true"
```
```xml
<testsuite name="tests.SearchTests" tests="3" skipped="0" failures="0" errors="0"
           timestamp="2026-12-01T19:31:23" hostname="ANN-PC" time="5.724">
```
```
allure generate build/allure-results -c -o build/allure-report --name FinalCheck
Report successfully generated to build\allure-report
```
```json
{"reportName":"FinalCheck","statistic":{"failed":0,"broken":0,
 "skipped":0,"passed":3,"unknown":0,"total":3}}
```
Итог: **3 теста зелёные** с defaults и в headless, отчёт собирается (3 passed).

### Статусы CI (сводка по ранее полученным реальным запускам)

| Сценарий | Где проверено | Статус / результат |
|---|---|---|
| Зелёный прогон | GitHub Actions, run 46306547868 | ✓ success, tests=3 failures=0 |
| Падение assertion | GitHub Actions, run 46307164722 | X failure, JUnit failures=1, Allure failed=1, артефакты сохранены |
| Ошибка сборки | GitHub Actions, run 46307564612 | X failure, результатов нет, отчёт **не** генерируется, upload отчёта skipped |
| Публикация отчёта | GitHub Pages, run 46310858659 | ✓ success, HTTP 200 |
| Telegram success | GitHub Actions, run 46593752350 | сообщение доставлено, job success |
| Telegram failure | GitHub Actions, run 46594390651 | сообщение `FAILURE` доставлено, job остался failure |
| Telegram error/skipped/битый XML/timeout/`ok=false`/ошибка доставки | локально (mock HTTP + fixtures) | 18 mock-тестов `OK`; исходный failure не маскируется |
| Jenkins зелёный | **локальный Jenkins (Docker)**, build #2 | SUCCESS, pass=3 fail=0 |
| Jenkins падение assertion | **локальный Jenkins (Docker)**, build #3 | UNSTABLE, pass=2 fail=1, Allure-отчёт собран |
| Jenkins ошибка сборки | **локальный Jenkins (Docker)**, build #5 | FAILURE, результатов нет, отчёт skipped |

Статусы корректны во всех проверенных сценариях: падение тестов не маскируется
(нет ретраев/`@Disabled`/`continue-on-error`), ошибка сборки отличается от
падения тестов, ошибка уведомления не скрывает исходный failure.

## Итог: проверено / непроверено

### Проверено локально
- 3 UI-теста: defaults и headless.
- Генерация Allure-отчёта (`passed=3`), шаги `@Step`, вложения при падении.
- Чистый checkout из HEAD проходит всю цепочку (тесты defaults/headless +
  Allure-отчёт).
- Telegram-логика без реальной отправки (mock HTTP, 18 сценариев).

### Проверено в реальном CI / на реальном инстансе
- **GitHub Actions (реальный hosted runner):** success, падение тестов, ошибка
  сборки, публикация в GitHub Pages.
- **Telegram:** реальная отправка success и failure.
- **Jenkins — только на локальном инстансе в Docker** (build #2 SUCCESS,
  #3 UNSTABLE, #5 FAILURE). На боевом/корпоративном Jenkins пайплайн
  **не запускался** — проверка ограничена локальным Docker-инстансом.

### Осталось непроверенным
- **Jenkins на боевом / выделенном агенте** — не запускался; проверка только
  на локальном Docker-инстансе (root-агент). На эфемерном/не-root агенте
  поведение (в т.ч. необходимость `--no-sandbox`) не проверялось.
- **Firefox** — на машине только Chrome; `-Dbrowser=firefox` не прогонялся.
- **Telegram: реальная отправка error/skipped/битый XML/timeout/`ok=false`/ошибка
  доставки** — покрыто только mock-проверкой, реальной отправкой не прогонялось.
- **Отмена workflow** и её уведомление — по решению не уведомляется; реальная
  отмена не моделировалась.

## Ограничения и риски

- Внешние зависимости (github.com, GitHub Actions, Pages, Telegram API)
  унаследованы из фаз 2–7; ретраи для маскировки падений не используются.
- CDP mismatch (Chrome 158 vs devtools в Selenium 4.49.0 ≤ v153) остаётся,
  на тесты не влияет.
- Jenkins проверен только на локальном Docker-инстансе; перенос на другой
  агент требует повторной проверки окружения (Java/браузер/права/`--no-sandbox`).
- Локальный стенд `docker/` удалён из рабочей папки и в git не входил —
  воспроизвести Jenkins-проверку с нуля потребует заново поднять стенд.

## Критерий фазы 8 (финальный чек-лист)

- Чистый checkout проходит всю цепочку — **выполнено** (3 теста defaults/headless
  + Allure-отчёт из чистой копии HEAD).
- Секретов и generated artifacts в git нет — **выполнено** (в отслеживаемых
  файлах только обращения к env-переменным, не значения; `build/`,
  `allure-*`, стенд и `_allure_live/` не отслеживаются).
- Статусы CI корректны при падении тестов, ошибке сборки, отсутствии
  результатов и ошибке уведомления — **выполнено** (см. сводную таблицу).
- Отдельно перечислено «проверено локально / в реальном CI / осталось
  непроверенным» — **выполнено** (раздел выше; Jenkins отмечен как локальный).
