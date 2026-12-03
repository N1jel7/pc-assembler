package by.bsu.n1jel.pc.assembler.web;

import by.bsu.n1jel.pc.assembler.AbstractIntegrationTest;
import by.bsu.n1jel.pc.assembler.dto.response.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BrowseSearchTest extends AbstractIntegrationTest {
    @SuppressWarnings("unchecked")
    private <T> List<T> items(ResultActions response, String attribute) throws Exception {
        response.andExpect(status().isOk());
        return (List<T>) response.andReturn().getModelAndView().getModel().get(attribute);
    }

    @Test void componentSearchMatchesMiddleWordsIgnoringCaseAndWhitespace() throws Exception {
        List<ComponentInfoResponseDto> found = items(mockMvc.perform(get("/components").param("query", "   RYZEN   7800  ")), "components");
        assertThat(found).extracting(ComponentInfoResponseDto::getName).containsExactly("AMD Ryzen 7 7800X3D");
    }

    @Test void componentSearchAlsoMatchesSpecificationsAndBrand() throws Exception {
        List<ComponentInfoResponseDto> socket = items(mockMvc.perform(get("/components").param("query", "AM5").param("componentType", seededComponentTypeId("Процессор").toString())), "components");
        assertThat(socket).isNotEmpty().allMatch(c -> c.getSpecifications().stream().anyMatch(s -> "AM5".equals(s.value())));
        assertThat(socket).extracting(ComponentInfoResponseDto::getName).contains("AMD Ryzen 7 7800X3D");
        List<ComponentInfoResponseDto> brand = items(mockMvc.perform(get("/components").param("query", "intel процессор")), "components");
        assertThat(brand).isNotEmpty().allMatch(c -> c.getProducerName().equals("Intel") && c.getComponentTypeName().equals("Процессор"));
    }

    @Test void availabilityFalseFindsOnlyUnavailableAndCombinedFiltersWork() throws Exception {
        String prefix = unique("Stock");
        long producer = createProducer(unique("Brand"), "Польша");
        long type = createComponentType(unique("Type"));
        long spec = createSpecificationType(unique("Spec"), "info");
        long out = createComponent(prefix + " none", producer, type, "125.50", 0, spec, "value");
        createComponent(prefix + " available", producer, type, "100", 4, spec, "value");
        List<ComponentInfoResponseDto> found = items(mockMvc.perform(get("/components").param("query", prefix)
                .param("producer", "" + producer).param("componentType", "" + type).param("inStock", "false")
                .param("priceFrom", "120").param("priceTo", "130")), "components");
        assertThat(found).extracting(ComponentInfoResponseDto::getId).containsExactly(out);
    }

    @Test void percentAndUnderscoreAreLiteralAndSortIsWhitelisted() throws Exception {
        String prefix = unique("Literal");
        long producer = createProducer(unique("Brand"), "США");
        long type = createComponentType(unique("Type"));
        long spec = createSpecificationType(unique("Spec"), "info");
        long literal = createComponent(prefix + "_50%", producer, type, "1", 1, spec, "value");
        createComponent(prefix + "A500", producer, type, "2", 1, spec, "value");
        List<ComponentInfoResponseDto> found = items(mockMvc.perform(get("/components").param("query", prefix + "_50%")
                .param("sort", "e.price desc; delete from components")), "components");
        assertThat(found).extracting(ComponentInfoResponseDto::getId).containsExactly(literal);
    }

    @Test void priceSortAndPaginationKeepAllFilters() throws Exception {
        String prefix = unique("Paging");
        long producer = createProducer(unique("Brand"), "Германия");
        long type = createComponentType(unique("Type"));
        long spec = createSpecificationType(unique("Spec"), "info");
        for (int i = 0; i < 13; i++) createComponent(prefix + " " + i, producer, type, "" + (100 + i), 1, spec, "value");
        var response = mockMvc.perform(get("/components").param("query", prefix).param("sort", "price_asc")
                .param("producer", "" + producer).param("priceFrom", "100").param("priceTo", "120"));
        List<ComponentInfoResponseDto> first = items(response, "components");
        assertThat(first).hasSize(12).extracting(ComponentInfoResponseDto::getPrice).isSorted();
        String html = body(response);
        assertThat(html).contains("priceFrom=100", "priceTo=120", "sort=price_asc", "page=2", "data-search-results");
        List<ComponentInfoResponseDto> last = items(mockMvc.perform(get("/components").param("query", prefix).param("sort", "price_asc").param("page", "2")), "components");
        assertThat(last).hasSize(1);
        assertThat(last.getFirst().getPrice()).isEqualByComparingTo("112");
    }

    @Test void badBudgetShowsInlineErrorAndOutOfRangePagesAreClamped() throws Exception {
        mockMvc.perform(get("/components").param("priceFrom", "500").param("priceTo", "100"))
                .andExpect(status().isOk()).andExpect(model().attribute("totalElements", 0L))
                .andExpect(content().string(containsString("Цена «от» не должна быть больше цены «до»")));
        mockMvc.perform(get("/components").param("query", "7800X3D").param("page", "99999"))
                .andExpect(status().isOk()).andExpect(model().attribute("currentPage", 1));
        mockMvc.perform(get("/producers").param("page", "-10")).andExpect(status().isOk());
    }

    @Test void manufacturerSearchMatchesCountryAndPartOfName() throws Exception {
        List<ProducerInfoResponseDto> list = items(mockMvc.perform(get("/producers").param("query", "ntel")), "producers");
        assertThat(list).extracting(ProducerInfoResponseDto::getName).contains("Intel");
        String name = unique("CountryBrand");
        createProducer(name, "Литва");
        List<ProducerInfoResponseDto> country = items(mockMvc.perform(get("/producers").param("query", "ЛИТВА").param("country", "Литва")), "producers");
        assertThat(country).extracting(ProducerInfoResponseDto::getName).contains(name);
    }

    @Test void characteristicSearchMatchesDescriptionCodeAndFormat() throws Exception {
        List<SpecificationTypeInfoResponseDto> code = items(mockMvc.perform(get("/specification-types").param("query", "socket")), "specificationTypes");
        assertThat(code).isNotEmpty().anyMatch(s -> "socket".equals(s.code()));
        List<SpecificationTypeInfoResponseDto> numbers = items(mockMvc.perform(get("/specification-types").param("valueType", "NUMBER")), "specificationTypes");
        assertThat(numbers).isNotEmpty().allMatch(s -> s.valueType().name().equals("NUMBER"));
        String needle = unique("Description");
        String name = unique("Custom");
        createSpecificationType(name, needle);
        List<SpecificationTypeInfoResponseDto> description = items(mockMvc.perform(get("/specification-types").param("query", needle.substring(2))), "specificationTypes");
        assertThat(description).extracting(SpecificationTypeInfoResponseDto::name).containsExactly(name);
    }

    @Test void cabinetFiltersDraftsWithoutExposingThemInPublicSearch() throws Exception {
        String prefix = unique("Private");
        createBuild(prefix + " one"); createBuild(prefix + " two");
        List<BuildInfoResponseDto> mine = items(mockMvc.perform(get("/account").param("query", prefix.substring(2)).param("status", "DRAFT").param("visibility", "PRIVATE")), "myBuilds");
        assertThat(mine).hasSize(2);
        mockMvc.perform(get("/builds").param("query", prefix)).andExpect(model().attribute("totalElements", 0L));
    }

    @Test void buildSearchMatchesComponentAndProcessorWithPriceSorting() throws Exception {
        long id = createBuild(unique("Configuration"));
        createPartition(id, 1L, 1);
        List<BuildInfoResponseDto> builds = items(mockMvc.perform(get("/admin/builds").param("query", "13900K")
                .param("processor", "Intel").param("priceFrom", "500").param("sort", "price_desc")), "builds");
        assertThat(builds).extracting(BuildInfoResponseDto::getBuildId).contains(id);
        assertThat(builds).extracting(b -> new java.math.BigDecimal(b.getPrice())).isSortedAccordingTo(Comparator.reverseOrder());
    }

    @Test void usersCanBeFoundByEmailFragmentAndRole() throws Exception {
        mockMvc.perform(get("/admin/users").param("query", "test.local").param("role", "ADMIN"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("admin@test.local")));
        mockMvc.perform(get("/admin/users").param("query", unique("absent")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Пользователь не найден")));
    }
}
