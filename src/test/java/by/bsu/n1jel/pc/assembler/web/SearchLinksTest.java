package by.bsu.n1jel.pc.assembler.web;

import by.bsu.n1jel.pc.assembler.controller.SearchLinks;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.assertj.core.api.Assertions.assertThat;

class SearchLinksTest {
    @Test void linksPreserveLiteralPlusPercentAndFilters() {
        var request = new MockHttpServletRequest("GET", "/components");
        request.setQueryString("query=RTX%2B+50%25&priceFrom=100&priceTo=900&sort=price_asc");
        var links = new SearchLinks(request);
        assertThat(links.url("page", 2)).contains("query=RTX%2B+50%25", "priceFrom=100", "priceTo=900", "sort=price_asc", "page=2");
        assertThat(links.without("priceFrom")).doesNotContain("priceFrom=").contains("priceTo=900");
    }

    @Test void resetPreservesSlotSelectionButNotSearchOrPage() {
        var request = new MockHttpServletRequest("GET", "/components/select");
        request.setQueryString("query=test&page=8&buildId=12&componentType=51&returnUrl=%2Fbuilds%2F12%2Fedit");
        String reset = new SearchLinks(request).reset();
        assertThat(reset).contains("buildId=12", "componentType=51", "returnUrl=%2Fbuilds%2F12%2Fedit").doesNotContain("query=", "page=");
    }

    @Test void postBodiesAndUnrelatedQueryParametersAreNotCopiedIntoLinks() {
        var request = new MockHttpServletRequest("POST", "/account/password");
        request.setParameter("password", "secret");
        assertThat(new SearchLinks(request).url("page", 2)).doesNotContain("secret", "password=");
    }
}
