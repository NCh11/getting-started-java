package pages;

import com.codeborne.selenide.SelenideElement;
import io.qameta.allure.Step;

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Selenide.$;

/**
 * Страница репозитория GitHub: проверки названия и канонического URL.
 */
public class RepositoryPage {

    private final SelenideElement repoNameLink = $("[data-testid='repo-name-link']");
    private final SelenideElement ogUrlMeta = $("meta[property='og:url']");

    @Step("Проверить название репозитория: {name}")
    public RepositoryPage shouldHaveName(String name) {
        repoNameLink.shouldHave(text(name));
        return this;
    }

    @Step("Проверить канонический URL: {url}")
    public RepositoryPage shouldHaveCanonicalUrl(String url) {
        ogUrlMeta.shouldHave(attribute("content", url));
        return this;
    }
}