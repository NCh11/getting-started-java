package tests;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.qameta.allure.selenide.AllureSelenide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.openqa.selenium.chrome.ChromeOptions;

import java.util.Arrays;
import java.util.List;

/**
 * Базовый класс для UI-тестов: настройка Selenide из системных свойств.
 * Параметры передаются через -D и явно пробрасываются из Gradle в тестовую JVM (см. build.gradle).
 */
public class TestBase {

    @BeforeAll
    static void addAllureListener() {
        // Listener Allure для Selenide: добавляет шаги Selenide,
        // а при падении — screenshot и page source (дефолты AllureSelenide).
        SelenideLogger.addListener("AllureSelenide",
                new AllureSelenide().screenshots(true).savePageSource(true));
    }

    @BeforeEach
    void setUp() {
        Configuration.baseUrl = System.getProperty("baseUrl", "https://github.com");
        Configuration.browser = System.getProperty("browser", "chrome");
        Configuration.browserSize = System.getProperty("browserSize", "1366x768");
        Configuration.headless = Boolean.parseBoolean(System.getProperty("headless", "false"));

        // CI-специфичные аргументы браузера, например --no-sandbox на hosted runner.
        // Осознанный компромисс только для CI; локально параметр не передаётся.
        // Несколько аргументов разделяются запятой или пробелом.
        String chromeArgs = System.getProperty("chromeArgs");
        if (chromeArgs != null && !chromeArgs.isBlank()) {
            ChromeOptions options = new ChromeOptions();
            List<String> args = Arrays.stream(chromeArgs.trim().split("[,;]+"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
            options.addArguments(args);
            Configuration.browserCapabilities = options;
        }
    }

    @AfterEach
    void tearDown() {
        Selenide.closeWebDriver();
    }
}