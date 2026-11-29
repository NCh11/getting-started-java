package pages;

import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Selenide.$;

/**
 * Страница поиска GitHub: открытие страницы и ввод поискового запроса.
 */
public class SearchPage {

    private final SelenideElement searchInput = $("[aria-label='Search GitHub']");

    public SearchPage open() {
        Selenide.open("/search");
        return this;
    }

    public SearchResultsPage searchFor(String query) {
        searchInput.setValue(query).pressEnter();
        return new SearchResultsPage();
    }
}