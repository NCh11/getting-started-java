package pages;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Selenide.$;

/**
 * Страница репозитория GitHub: проверки названия и канонического URL.
 */
public class RepositoryPage {

    private final SelenideElement repoNameLink = $("[data-testid='repo-name-link']");
    private final SelenideElement ogUrlMeta = $("meta[property='og:url']");

    public RepositoryPage shouldHaveName(String name) {
        repoNameLink.shouldHave(text(name));
        return this;
    }

    public RepositoryPage shouldHaveCanonicalUrl(String url) {
        ogUrlMeta.shouldHave(attribute("content", url));
        return this;
    }
}