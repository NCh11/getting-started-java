package pages;

import com.codeborne.selenide.SelenideElement;
import io.qameta.allure.Step;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;

/**
 * Страница результатов поиска GitHub: проверки выдачи и переход в репозиторий.
 */
public class SearchResultsPage {

    private final SelenideElement resultsList = $("[data-testid='results-list']");
    private final SelenideElement emptyStateTitle = $("h3");

    @Step("Проверить, что в результатах есть: {expectedText}")
    public SearchResultsPage shouldHaveResult(String expectedText) {
        resultsList.shouldHave(text(expectedText));
        return this;
    }

    @Step("Проверить пустое состояние выдачи")
    public SearchResultsPage shouldBeEmpty() {
        emptyStateTitle.shouldHave(text("Your search did not match any repositories"));
        return this;
    }

    @Step("Открыть репозиторий: {href}")
    public RepositoryPage openRepository(String href) {
        resultsList.$("a[href='" + href + "']")
                .shouldBe(visible)
                .click();
        return new RepositoryPage();
    }
}