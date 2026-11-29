package tests;

import org.junit.jupiter.api.Test;
import pages.SearchPage;

public class SearchTests extends TestBase {

    @Test
    void successfulSearchTest() {
        new SearchPage().open()
                .searchFor("qa.guru")
                .shouldHaveResult("QA.GURU");
    }

    @Test
    void searchAndOpenRepositoryTest() {
        new SearchPage().open()
                .searchFor("github/gitignore")
                .openRepository("/github/gitignore")
                .shouldHaveName("gitignore")
                .shouldHaveCanonicalUrl("https://github.com/github/gitignore");
    }

    @Test
    void searchWithImpossibleStarsFilterShowsEmptyStateTest() {
        new SearchPage().open()
                .searchFor("stars:<0")
                .shouldBeEmpty();
    }
}