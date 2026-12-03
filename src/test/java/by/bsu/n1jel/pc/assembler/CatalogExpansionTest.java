package by.bsu.n1jel.pc.assembler;

import by.bsu.n1jel.pc.assembler.service.api.CompatibilityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CatalogExpansionTest extends AbstractIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired CompatibilityService compatibility;
    @Autowired PlatformTransactionManager transactions;

    private static final List<String> PRODUCTS = List.of(
            "AMD Ryzen 5 5600",
            "AMD Ryzen 5 5600G",
            "AMD Ryzen 7 5700G",
            "AMD Ryzen 7 5700X",
            "AMD Ryzen 5 7600",
            "AMD Ryzen 7 7700",
            "Intel Core i3-12100",
            "Intel Core i5-12400F",
            "MSI B550M PRO-VDH WIFI",
            "ASUS PRIME B550M-A",
            "ASRock B550M Pro4",
            "MSI PRO B660M-A DDR4",
            "Kingston Fury Beast DDR4 16GB (2x8GB) 3200",
            "Kingston Fury Beast DDR4 64GB (2x32GB) 3200",
            "Kingston Fury Beast DDR5 16GB (2x8GB) 5200",
            "Kingston Fury Beast DDR5 64GB (2x32GB) 5200",
            "Corsair Vengeance LPX DDR4 32GB (2x16GB) 3200",
            "G.Skill Ripjaws S5 DDR5 32GB (2x16GB) 5200",
            "Crucial MX500 500GB",
            "Crucial MX500 1TB",
            "Crucial MX500 2TB",
            "Crucial P3 1TB",
            "Crucial P3 2TB",
            "Kingston NV2 1TB",
            "Kingston NV2 2TB",
            "Samsung 980 1TB",
            "Western Digital Blue 1TB",
            "Seagate BarraCuda 2TB",
            "Seagate BarraCuda 4TB",
            "Corsair CX550",
            "Corsair CX650",
            "Corsair RM750e",
            "Corsair RM850e",
            "Corsair 4000D Airflow Black",
            "Corsair 4000D Airflow White",
            "Deepcool AK400",
            "Deepcool AK500",
            "Deepcool AK620",
            "ARCTIC P12 PWM Black",
            "ARCTIC P12 PWM White",
            "ARCTIC P14 PWM Black",
            "Sapphire PULSE Radeon RX 6600 8GB",
            "Sapphire PULSE Radeon RX 7600 8GB",
            "ASUS Dual GeForce RTX 4060 OC 8GB");

    @Test void newProductsHaveAllRequiredCompatibilitySpecifications() {
        for (String name : PRODUCTS) {
            Long id = jdbc.queryForObject("select min(id) from components where name = ?", Long.class, name);
            assertThat(id).as(name).isNotNull();
            Integer missing = jdbc.queryForObject("""
                    select count(*) from components c
                    join component_type_specifications required on required.component_type_id = c.component_type_id
                    left join specifications s on s.component_id = c.id and s.type_id = required.specification_type_id
                    where c.id = ? and (s.id is null or trim(s.value) = '')
                    """, Integer.class, id);
            assertThat(missing).as("Required specs: " + name).isZero();
        }
    }

    @Test void allPublishedExamplesAreCompleteAndCompatible() {
        var ids = jdbc.queryForList("select id from builds where name like 'Каталог · %' and status = 'READY'", Long.class);
        assertThat(ids).hasSize(10);
        for (Long id : ids) {
            var report = compatibility.checkBuild(id);
            assertThat(report.issues().stream().filter(issue -> issue.severity().name().equals("ERROR")).toList())
                    .as("Build " + id).isEmpty();
            assertThat(report.complete()).as("Complete build " + id).isTrue();
            assertThat(report.compatible()).as("Compatible build " + id).isTrue();
            assertThat(jdbc.queryForObject("select calculate_build_cost(?)", java.math.BigDecimal.class, id)).isPositive();
        }
    }

    @Test void examplesBelongToAdminAndPublicBrowseExcludesDrafts() throws Exception {
        assertThat(jdbc.queryForObject("""
                select count(*) from builds b join app_users u on u.id = b.owner_id
                where b.name like 'Каталог · %' and u.role = 'ADMIN'
                """, Integer.class)).isEqualTo(12);
        mockMvc.perform(get("/builds").param("query", "Каталог ·"))
                .andExpect(status().isOk()).andExpect(model().attribute("totalElements", 10L));
        assertThat(jdbc.queryForObject("""
                select count(*) from builds where name like 'Каталог · %'
                and status = 'DRAFT' and visibility = 'PRIVATE'
                """, Integer.class)).isEqualTo(2);
    }

    @Test void repeatedSeedDoesNotDuplicateOrOverwriteExistingProducts() throws Exception {
        String sql = new ClassPathResource("db/changelog/changeset/v10/catalog-expansion.sql")
                .getContentAsString(StandardCharsets.UTF_8);
        var before = jdbc.queryForList("select id,name,price,stock_quantity from components order by id");
        Integer buildCount = jdbc.queryForObject("select count(*) from builds", Integer.class);
        Integer specCount = jdbc.queryForObject("select count(*) from specifications", Integer.class);
        new TransactionTemplate(transactions).executeWithoutResult(status -> jdbc.execute(sql));
        assertThat(jdbc.queryForList("select id,name,price,stock_quantity from components order by id")).isEqualTo(before);
        assertThat(jdbc.queryForObject("select count(*) from builds", Integer.class)).isEqualTo(buildCount);
        assertThat(jdbc.queryForObject("select count(*) from specifications", Integer.class)).isEqualTo(specCount);
    }
}

