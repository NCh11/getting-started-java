package tests;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.qameta.allure.selenide.AllureSelenide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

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
    }

    @AfterEach
    void tearDown() {
        Selenide.closeWebDriver();
    }
}