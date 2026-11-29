package tests;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/**
 * Базовый класс для UI-тестов: настройка Selenide из системных свойств.
 * Параметры передаются через -D и явно пробрасываются из Gradle в тестовую JVM (см. build.gradle).
 */
public class TestBase {

    @BeforeEach
    void setUp() {
        Configuration.baseUrl = System.getProperty("baseUrl", "https://github.com");
        Configuration.browser = System.getProperty("browser", "chrome");
        Configuration.browserSize = System.getProperty("browserSize", "1366x768");
        Configuration.headless = Boolean.parseBoolean(System.getProperty("headless", "false"));
    }

    @AfterEach
    void tearDown() {
        Selenide.closeWebDriver();
    }
}