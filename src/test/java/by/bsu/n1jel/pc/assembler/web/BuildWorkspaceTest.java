package by.bsu.n1jel.pc.assembler.web;

import by.bsu.n1jel.pc.assembler.AbstractIntegrationTest;
import by.bsu.n1jel.pc.assembler.repository.BuildRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithAnonymousUser;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BuildWorkspaceTest extends AbstractIntegrationTest {
    @Autowired BuildRepository repository;
    @Autowired by.bsu.n1jel.pc.assembler.service.AccountService accounts;

    private long component(String name) throws Exception {
        List<Number> ids = JsonPath.read(body(mockMvc.perform(get("/api/v1/components"))), "$[?(@.name == '%s')].id".formatted(name));
        return ids.getFirst().longValue();
    }

    private void complete(long id) throws Exception {
        for (String name : List.of("AMD Ryzen 7 7800X3D", "MSI MPG B650 Carbon WiFi", "Corsair Vengeance DDR5 32GB",
                "NVIDIA RTX 4070 Ti", "Samsung 990 Pro 1TB", "Corsair RM850x 850W", "Corsair 5000D Airflow", "Deepcool AK620"))
            postJson("/api/v1/configurator/" + id + "/component", "{\"componentId\":" + component(name) + "}").andExpect(status().isOk());
    }

    @Test void openingEditorDoesNotCreateBuildOrShowIncompleteWarnings() throws Exception {
        long count = repository.count();
        mockMvc.perform(get("/builds/create")).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-configurator")))
                .andExpect(content().string(containsString("data-choose")))
                .andExpect(content().string(not(containsString("Сначала сохрани сборку"))))
                .andExpect(content().string(not(containsString("Не выбран обязательный компонент"))))
                .andExpect(content().string(not(containsString(">Сохранить</button>"))));
        assertThat(repository.count()).isEqualTo(count);
    }

    @Test void firstChoiceCreatesPrivateDraftAndRetryDoesNotDuplicate() throws Exception {
        String key = UUID.randomUUID().toString();
        String json = "{\"name\":\"Моя сборка\",\"componentId\":" + component("AMD Ryzen 7 7800X3D") + ",\"draftKey\":\"" + key + "\"}";
        long before = repository.count();
        var first = postJson("/api/v1/configurator/start", json).andExpect(status().isOk())
                .andExpect(jsonPath("$.build.status").value("DRAFT"))
                .andExpect(jsonPath("$.build.visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.build.partitions.length()").value(1))
                .andExpect(jsonPath("$.selectedRequired").value(1)).andExpect(jsonPath("$.totalRequired").value(6));
        long id = readLong(first, "$.build.buildId");
        postJson("/api/v1/configurator/start", json).andExpect(status().isOk()).andExpect(jsonPath("$.build.buildId").value(id));
        assertThat(repository.count()).isEqualTo(before + 1);
    }

    @Test void failedFirstChoiceLeavesNoEmptyDraft() throws Exception {
        long before = repository.count();
        postJson("/api/v1/configurator/start", "{\"componentId\":-1,\"draftKey\":\"" + UUID.randomUUID() + "\"}").andExpect(status().isNotFound());
        assertThat(repository.count()).isEqualTo(before);
    }

    @Test void autosavePersistsNameQuantityAndChecksCompatibility() throws Exception {
        long id = createBuild("Before");
        postJson("/api/v1/configurator/" + id + "/component", "{\"componentId\":" + component("Samsung DDR5 16GB") + "}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.build.partitions.length()").value(1));
        long part = readLong(mockMvc.perform(get("/api/v1/configurator/" + id)), "$.build.partitions[0].buildPartitionId");
        patchJson("/api/v1/configurator/" + id, "{\"name\":\"Мой рабочий ПК\",\"quantities\":{\"" + part + "\":2}}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.build.name").value("Мой рабочий ПК"))
                .andExpect(jsonPath("$.build.partitions[0].quantity").value(2));
        mockMvc.perform(get("/api/v1/configurator/" + id)).andExpect(jsonPath("$.build.partitions[0].quantity").value(2));
    }

    @Test void cannotFinishOrPublishIncompleteBuildThroughAnyRoute() throws Exception {
        long id = createBuild("Draft");
        postJson("/api/v1/configurator/" + id + "/finish", "{\"visibility\":\"PRIVATE\"}").andExpect(status().isBadRequest());
        postJson("/api/v1/configurator/" + id + "/finish", "{\"visibility\":\"PUBLIC\"}").andExpect(status().isBadRequest());
        patchJson("/api/v1/builds/edit", "{\"buildId\":" + id + ",\"visibility\":\"PUBLIC\"}").andExpect(status().isBadRequest());
        postJson("/api/v1/builds/create", "{\"name\":\"Bypass\",\"visibility\":\"PUBLIC\"}").andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/configurator/" + id)).andExpect(jsonPath("$.build.status").value("DRAFT"))
                .andExpect(jsonPath("$.build.visibility").value("PRIVATE"));
    }

    @Test void finishedBuildCanStayPrivateOrBecomePublicAndEditingPartsReturnsToDraft() throws Exception {
        long id = createBuild("Complete");
        complete(id);
        mockMvc.perform(get("/api/v1/configurator/" + id)).andExpect(jsonPath("$.selectedRequired").value(6))
                .andExpect(jsonPath("$.totalRequired").value(6));
        postJson("/api/v1/configurator/" + id + "/finish", "{\"visibility\":\"PRIVATE\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.build.status").value("READY"))
                .andExpect(jsonPath("$.build.visibility").value("PRIVATE"));
        postJson("/api/v1/configurator/" + id + "/finish", "{\"visibility\":\"PUBLIC\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.build.visibility").value("PUBLIC"));
        patchJson("/api/v1/configurator/" + id, "{\"name\":\"Новое имя\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.build.status").value("READY"));
        postJson("/api/v1/configurator/" + id + "/component", "{\"componentId\":" + component("MSI PRO Z790-A WiFi") + "}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.build.status").value("DRAFT"))
                .andExpect(jsonPath("$.build.visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.compatibility.errors").value(greaterThan(0)));
        postJson("/api/v1/configurator/" + id + "/finish", "{\"visibility\":\"PUBLIC\"}").andExpect(status().isBadRequest());
    }

    @Test void storageAlternativesCountOnceAndFansDoNotAffectRequiredProgress() throws Exception {
        long id = createBuild("Progress");
        postJson("/api/v1/configurator/" + id + "/component", "{\"componentId\":" + component("Samsung 990 Pro 1TB") + "}").andExpect(status().isOk());
        postJson("/api/v1/configurator/" + id + "/component", "{\"componentId\":" + component("Seagate BarraCuda 2TB") + "}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.selectedRequired").value(1))
                .andExpect(jsonPath("$.totalRequired").value(6));
    }

    @Test void pickerWorksBeforeFirstSaveAndPreservesOwnershipChecks() throws Exception {
        long cpu = seededComponentTypeId("Процессор");
        mockMvc.perform(get("/api/v1/configurator/components").param("type", "" + cpu).param("query", "AMD"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isNotEmpty());
        long id = createBuild("Mine");
        String other = unique("other") + "@test.local";
        accounts.register("Другой пользователь", other, "Password12345!", "Password12345!");
        mockMvc.perform(get("/api/v1/configurator/" + id)
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(other).roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test @WithAnonymousUser void guestCannotUseAutosaveApi() throws Exception {
        postJson("/api/v1/configurator/start", "{}").andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/configurator/components").param("type", "1")).andExpect(status().isUnauthorized());
    }
}
