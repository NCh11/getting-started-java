import org.junit.jupiter.api.Test;

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.open;

public class SearchTests extends TestBase {

    @Test
    void successfulSearchTest() {
        open("/search");
        $("[aria-label='Search GitHub']").setValue("qa.guru").pressEnter();
        $("[data-testid='results-list']").shouldHave(text("QA.GURU"));
    }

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
}
