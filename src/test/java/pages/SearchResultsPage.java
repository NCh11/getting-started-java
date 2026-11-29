package pages;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;

/**
 * Страница результатов поиска GitHub: проверки выдачи и переход в репозиторий.
 */
public class SearchResultsPage {

    private final SelenideElement resultsList = $("[data-testid='results-list']");
    private final SelenideElement emptyStateTitle = $("h3");

    public SearchResultsPage shouldHaveResult(String expectedText) {
        resultsList.shouldHave(text(expectedText));
        return this;
    }

    public SearchResultsPage shouldBeEmpty() {
        emptyStateTitle.shouldHave(text("Your search did not match any repositories"));
        return this;
    }

    public RepositoryPage openRepository(String href) {
        resultsList.$("a[href='" + href + "']")
                .shouldBe(visible)
                .click();
        return new RepositoryPage();
    }
}