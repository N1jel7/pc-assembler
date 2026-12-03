package by.bsu.n1jel.pc.assembler.web;

import by.bsu.n1jel.pc.assembler.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.beans.factory.annotation.Autowired;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

class GalleryFeaturesTest extends AbstractIntegrationTest {
    @Autowired by.bsu.n1jel.pc.assembler.service.AccountService accounts;

    private Long photo(String type, Long id, String label) throws Exception {
        return readLong(mockMvc.perform(multipart("/api/v1/images/upload")
                .file(new MockMultipartFile("file", label + ".png", "image/png", new byte[]{1, 2, 3}))
                .param("objectType", type).param("objectId", id.toString()))
                .andExpect(status().isOk()), "$.id");
    }

    @Test void orderSurvivesReloadAndNewUploadsAndCoverFallsBackAfterDelete() throws Exception {
        Long id = createBuild(unique("Gallery"));
        Long first = photo("BUILD", id, "first");
        Long second = photo("BUILD", id, "second");
        postJson("/api/v1/images/builds/" + id + "/order", "[" + second + "," + first + "]")
                .andExpect(status().isOk());
        Long third = photo("BUILD", id, "third");
        mockMvc.perform(get("/api/v1/builds/{id}", id))
                .andExpect(jsonPath("$.images[0].id").value(second))
                .andExpect(jsonPath("$.images[1].id").value(first))
                .andExpect(jsonPath("$.images[2].id").value(third))
                .andExpect(jsonPath("$.avatar").value("/images/" + second));
        mockMvc.perform(delete("/api/v1/images/{id}", second)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/builds/{id}", id))
                .andExpect(jsonPath("$.avatar").value("/images/" + first));
    }

    @Test void cannotOrderForeignPhotosOrDuplicateIds() throws Exception {
        Long id = createBuild(unique("Own"));
        Long other = createBuild(unique("Other"));
        Long ownPhoto = photo("BUILD", id, "own");
        Long foreign = photo("BUILD", other, "foreign");
        postJson("/api/v1/images/builds/" + id + "/order", "[" + foreign + "]")
                .andExpect(status().is4xxClientError());
        postJson("/api/v1/images/builds/" + id + "/order", "[" + ownPhoto + "," + ownPhoto + "]")
                .andExpect(status().is4xxClientError());
        String email = unique("viewer") + "@test.local";
        accounts.register("Viewer", email, "Password123!", "Password123!");
        mockMvc.perform(post("/api/v1/images/builds/{id}/order", id).with(user(email).roles("USER"))
                .contentType("application/json").content("[" + ownPhoto + "]"))
                .andExpect(status().is4xxClientError());
        mockMvc.perform(post("/api/v1/images/builds/{id}/order", id).with(anonymous())
                .contentType("application/json").content("[" + ownPhoto + "]"))
                .andExpect(status().is4xxClientError());
    }

    @Test void componentFormPersistsPhotoOrderAndKeepsCatalogAvatar() throws Exception {
        Long producer = createProducer(unique("Brand"), "США");
        Long type = seededComponentTypeId("Видеокарта");
        String name = unique("GPU");
        Long id = createComponent(name, producer, type, "100", 1,
                createSpecificationType(unique("Spec"), ""), "8");
        Long a = photo("COMPONENT", id, "a");
        Long b = photo("COMPONENT", id, "b");
        mockMvc.perform(multipart("/components/{id}/edit", id)
                .param("name", name).param("producerId", producer.toString())
                .param("componentTypeId", type.toString()).param("price", "100").param("stockQuantity", "1")
                .param("keptImageIds", b.toString(), a.toString())).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/api/v1/components/{id}", id))
                .andExpect(jsonPath("$.images[0].id").value(b))
                .andExpect(jsonPath("$.images[1].id").value(a))
                .andExpect(jsonPath("$.avatar").value(startsWith("data:image/svg+xml")));
    }

    @Test void automaticCoverUsesComponentPhotoAndOwnPhotoTakesPriority() throws Exception {
        Long id = createBuild(unique("Cover"));
        Long producer = createProducer(unique("Brand"), "США");
        Long gpu = createComponent(unique("GPU"), producer, seededComponentTypeId("Видеокарта"),
                "100", 1, createSpecificationType(unique("Spec"), ""), "8");
        Long image = photo("COMPONENT", gpu, "gpu");
        postJson("/api/v1/configurator/" + id + "/component", "{\"componentId\":" + gpu + "}")
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/builds/{id}", id))
                .andExpect(jsonPath("$.coverImages[0]").value("/images/" + image));
        mockMvc.perform(get("/builds/{id}", id)).andExpect(status().isOk())
                .andExpect(content().string(containsString("build-cover--auto")));
        Long cover = photo("BUILD", id, "cover");
        mockMvc.perform(get("/api/v1/builds/{id}", id))
                .andExpect(jsonPath("$.coverImages", hasSize(0)))
                .andExpect(jsonPath("$.avatar").value("/images/" + cover));
    }
}
