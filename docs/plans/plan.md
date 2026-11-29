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
| 4 | Allure-отчёты | ⏳ не начата |
| 5 | GitHub Actions | ⏳ не начата |
| 6 | Telegram-уведомления | ⏳ не начата |
| 7 | Jenkins Pipeline | ⏳ не начата |
| 8 | Финал — mini-review | ⏳ не начат |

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
