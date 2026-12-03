package by.bsu.n1jel.pc.assembler.web;

import by.bsu.n1jel.pc.assembler.AbstractIntegrationTest;
import by.bsu.n1jel.pc.assembler.entity.AppUser;
import by.bsu.n1jel.pc.assembler.entity.enums.Role;
import by.bsu.n1jel.pc.assembler.repository.AppUserRepository;
import by.bsu.n1jel.pc.assembler.service.AccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WithAnonymousUser
class AccountSecurityTest extends AbstractIntegrationTest {
    private static final String PASSWORD = "UserPassword123!";
    @Autowired private AccountService accounts;
    @Autowired private AppUserRepository users;
    @Autowired private PasswordEncoder passwords;

    private AppUser member() {
        String email = unique("user") + "@test.local";
        accounts.register("Пользователь", email, PASSWORD, PASSWORD);
        return users.findByEmail(email).orElseThrow();
    }

    private MockHttpServletRequestBuilder as(AppUser u, MockHttpServletRequestBuilder request) {
        return request.with(user(u.getEmail()).roles(u.getRole().name()));
    }

    private long build(AppUser u, String visibility) throws Exception {
        long id = readLong(mockMvc.perform(as(u, post("/api/v1/builds/create"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + unique("Build") + "\",\"visibility\":\"PRIVATE\",\"ownerId\":999}"))
                .andExpect(status().isOk()), "$.buildId");
        if ("PUBLIC".equals(visibility)) {
            completeParts(u, id);
            mockMvc.perform(as(u, post("/api/v1/configurator/" + id + "/finish"))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"PUBLIC\"}"))
                    .andExpect(status().isOk());
        }
        return id;
    }

    private void completeParts(AppUser owner, long id) throws Exception {
        var list = body(mockMvc.perform(get("/api/v1/components")));
        for (String name : java.util.List.of("AMD Ryzen 7 7800X3D", "MSI MPG B650 Carbon WiFi", "Corsair Vengeance DDR5 32GB",
                "NVIDIA RTX 4070 Ti", "Samsung 990 Pro 1TB", "Corsair RM850x 850W", "Corsair 5000D Airflow", "Deepcool AK620")) {
            java.util.List<Number> ids = com.jayway.jsonpath.JsonPath.read(list, "$[?(@.name == '%s')].id".formatted(name));
            mockMvc.perform(as(owner, post("/api/v1/builds/partitions/create"))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"buildId\":" + id + ",\"componentId\":" + ids.getFirst() + ",\"quantity\":1}"))
                    .andExpect(status().isOk());
        }
    }

    private MockHttpSession login(AppUser u) throws Exception {
        org.springframework.security.test.context.TestSecurityContextHolder.clearContext();
        return (MockHttpSession) mockMvc.perform(post("/login").param("email", u.getEmail()).param("password", PASSWORD))
                .andExpect(authenticated().withUsername(u.getEmail())).andExpect(redirectedUrl("/account"))
                .andReturn().getRequest().getSession(false);
    }

    @Test void registrationNormalizesEmailHashesPasswordAndIgnoresRoleInjection() throws Exception {
        String email = unique("New") + "@TEST.LOCAL";
        mockMvc.perform(post("/register").param("email", " " + email + " ").param("name", "Имя")
                .param("password", PASSWORD).param("confirmation", PASSWORD).param("role", "ADMIN"))
                .andExpect(redirectedUrl("/login?registered"));
        AppUser u = users.findByEmail(email.toLowerCase(java.util.Locale.ROOT)).orElseThrow();
        assertThat(u.getRole()).isEqualTo(Role.USER);
        assertThat(u.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(passwords.matches(PASSWORD, u.getPasswordHash())).isTrue();
        mockMvc.perform(post("/register").param("email", email).param("name", "Другое имя")
                .param("password", PASSWORD).param("confirmation", PASSWORD))
                .andExpect(view().name("account/register")).andExpect(content().string(org.hamcrest.Matchers.containsString("уже зарегистрирован")));
    }

    @Test void invalidRegistrationAndLoginDoNotAuthenticate() throws Exception {
        mockMvc.perform(post("/register").param("email", "bad").param("name", "Имя")
                .param("password", "123").param("confirmation", "123"))
                .andExpect(view().name("account/register")).andExpect(unauthenticated());
        mockMvc.perform(post("/login").param("email", "missing@test.local").param("password", "wrong"))
                .andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
    }

    @Test void loginRotatesSessionAndLogoutEndsAccess() throws Exception {
        AppUser u = member();
        org.springframework.security.test.context.TestSecurityContextHolder.clearContext();
        MockHttpSession before = new MockHttpSession();
        String oldId = before.getId();
        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/login").session(before)
                .param("email", u.getEmail()).param("password", PASSWORD))
                .andExpect(authenticated()).andReturn().getRequest().getSession(false);
        assertThat(session.getId()).isNotEqualTo(oldId);
        mockMvc.perform(get("/account").session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(u.getEmail())));
        mockMvc.perform(post("/logout").session(session)).andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
        assertThat(session.isInvalid()).isTrue();
        mockMvc.perform(get("/account")).andExpect(status().is3xxRedirection());
    }

    @Test void guestCanBrowseButMustLoginToCreate() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/components")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("href=\"/components/create\""))));
        mockMvc.perform(get("/builds/create")).andExpect(status().is3xxRedirection());
        postJson("/api/v1/builds/create", "{\"name\":\"guest\"}").andExpect(status().isUnauthorized());
    }

    @Test void csrfIsRequiredForFormsAndApi() throws Exception {
        AppUser u = member();
        mockMvc.perform(as(u, post("/api/v1/builds/create")).with(csrf().useInvalidToken())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"blocked\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/login").with(csrf().useInvalidToken()).param("email", u.getEmail()).param("password", PASSWORD))
                .andExpect(status().isForbidden());
    }

    @Test void userCannotOpenAdminPagesOrChangeCatalog() throws Exception {
        AppUser u = member();
        for (String path : new String[]{"/producers", "/specification-types", "/admin/users", "/admin/builds",
                "/components/create", "/components/1/edit", "/api/v1/producers", "/api/v1/specifications/types"})
            mockMvc.perform(as(u, get(path))).andExpect(status().isForbidden());
        mockMvc.perform(as(u, post("/api/v1/components/create")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"hack\"}")).andExpect(status().isForbidden());
        mockMvc.perform(as(u, get("/account"))).andExpect(content().string(org.hamcrest.Matchers.not(
                org.hamcrest.Matchers.containsString("href=\"/producers\""))));
    }

    @Test void privateBuildOwnershipProtectsDetailEditCompatibilityAndLists() throws Exception {
        AppUser owner = member(), other = member();
        long id = build(owner, "PRIVATE");
        mockMvc.perform(as(owner, get("/api/v1/builds/" + id))).andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(owner.getId()));
        for (String path : new String[]{"/api/v1/builds/" + id, "/api/v1/builds/" + id + "/compatibility", "/builds/" + id}) {
            mockMvc.perform(get(path)).andExpect(status().isNotFound());
            mockMvc.perform(as(other, get(path))).andExpect(status().isNotFound());
        }
        mockMvc.perform(as(other, get("/builds/" + id + "/edit"))).andExpect(status().isForbidden());
        mockMvc.perform(as(other, patch("/api/v1/builds/edit")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"buildId\":" + id + ",\"visibility\":\"PUBLIC\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(other, delete("/api/v1/builds/" + id))).andExpect(status().isForbidden());
        mockMvc.perform(as(other, get("/components/select")).param("buildId", "" + id)
                .param("componentType", "1").param("returnUrl", "/"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/builds")).andExpect(jsonPath("$[?(@.buildId == " + id + ")]").isEmpty());
        mockMvc.perform(as(other, get("/api/v1/builds"))).andExpect(jsonPath("$[?(@.buildId == " + id + ")]").isEmpty());
        mockMvc.perform(as(owner, get("/account"))).andExpect(content().string(org.hamcrest.Matchers.containsString("/builds/" + id)));
        mockMvc.perform(as(other, get("/account"))).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("/builds/" + id))));
    }

    @Test void publicBuildCanBeReadButOnlyOwnerOrAdminCanEdit() throws Exception {
        AppUser owner = member(), other = member();
        long id = build(owner, "PUBLIC");
        mockMvc.perform(get("/builds/" + id)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("/builds/" + id + "/edit"))));
        mockMvc.perform(get("/api/v1/builds/" + id + "/compatibility")).andExpect(status().isOk());
        mockMvc.perform(as(other, post("/builds/" + id + "/edit")).param("name", "hack"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/builds")).andExpect(content().string(org.hamcrest.Matchers.containsString("/builds/" + id)));
        mockMvc.perform(patch("/api/v1/builds/edit").with(user("admin@test.local").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"buildId\":" + id + ",\"name\":\"Admin edited\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Admin edited"));
    }

    @Test void partitionEndpointsCannotReadOrModifyForeignPrivateBuild() throws Exception {
        AppUser owner = member(), other = member();
        long id = build(owner, "PRIVATE");
        long part = readLong(mockMvc.perform(as(owner, post("/api/v1/builds/partitions/create"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"buildId\":" + id + ",\"componentId\":1,\"quantity\":1}"))
                .andExpect(status().isOk()), "$.buildPartitionId");
        mockMvc.perform(as(other, get("/api/v1/builds/partitions/" + part))).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/builds/partitions")).andExpect(jsonPath("$[?(@.buildPartitionId == " + part + ")]").isEmpty());
        mockMvc.perform(as(other, patch("/api/v1/builds/partitions/edit")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"buildPartitionId\":" + part + ",\"quantity\":1}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(other, delete("/api/v1/builds/partitions/" + part))).andExpect(status().isForbidden());
        mockMvc.perform(as(other, post("/api/v1/builds/partitions/create"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"buildId\":" + id + ",\"componentId\":1,\"quantity\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test void privatePhotoStaysProtectedAcrossVisibilityChanges() throws Exception {
        AppUser owner = member(), other = member();
        long id = build(owner, "PRIVATE");
        completeParts(owner, id);
        MockMultipartFile file = new MockMultipartFile("file", "pic.png", "image/png", new byte[]{1, 2, 3});
        long image = readLong(mockMvc.perform(multipart("/api/v1/images/upload").file(file)
                .with(user(owner.getEmail()).roles("USER")).param("objectType", "BUILD").param("objectId", "" + id))
                .andExpect(status().isOk()), "$.id");
        mockMvc.perform(as(owner, get("/images/" + image))).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));
        mockMvc.perform(get("/images/" + image)).andExpect(status().isNotFound());
        mockMvc.perform(as(other, get("/api/v1/images/" + image))).andExpect(status().isNotFound());
        mockMvc.perform(as(other, delete("/api/v1/images/" + image))).andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/v1/images/upload").file(file).with(user(other.getEmail()).roles("USER"))
                .param("objectType", "BUILD").param("objectId", "" + id)).andExpect(status().isForbidden());
        mockMvc.perform(as(owner, patch("/api/v1/builds/edit")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"buildId\":" + id + ",\"visibility\":\"PUBLIC\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/images/" + image)).andExpect(status().isOk());
        mockMvc.perform(as(owner, patch("/api/v1/builds/edit")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"buildId\":" + id + ",\"visibility\":\"PRIVATE\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/images/" + image)).andExpect(status().isNotFound());
    }

    @Test void passwordChangeInvalidatesOtherSessionsAndOldPassword() throws Exception {
        AppUser u = member();
        MockHttpSession first = login(u), second = login(u);
        mockMvc.perform(post("/account/password").session(first).param("currentPassword", "wrong")
                .param("password", "NewPassword123!").param("confirmation", "NewPassword123!"))
                .andExpect(redirectedUrl("/account"));
        mockMvc.perform(post("/account/password").session(first).param("currentPassword", PASSWORD)
                .param("password", "NewPassword123!").param("confirmation", "NewPassword123!"))
                .andExpect(redirectedUrl("/login?passwordChanged"));
        mockMvc.perform(get("/account").session(second)).andExpect(unauthenticated());
        assertThat(passwords.matches(PASSWORD, users.findById(u.getId()).orElseThrow().getPasswordHash())).isFalse();
        mockMvc.perform(post("/login").param("email", u.getEmail()).param("password", "NewPassword123!"))
                .andExpect(authenticated());
    }

    @Test void onlyAdminCanAssignRolesAndLastAdminIsProtected() throws Exception {
        AppUser u = member();
        mockMvc.perform(as(u, post("/admin/users/" + u.getId() + "/role")).param("role", "ADMIN"))
                .andExpect(status().isForbidden());
        var admin = users.findByEmail("admin@test.local").orElseThrow();
        mockMvc.perform(as(admin, post("/admin/users/" + admin.getId() + "/role")).param("role", "USER"))
                .andExpect(flash().attribute("formError", "Нельзя убрать роль у последнего администратора"));
        MockHttpSession session = login(u);
        mockMvc.perform(as(admin, post("/admin/users/" + u.getId() + "/role")).param("role", "ADMIN"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/account").session(session)).andExpect(unauthenticated());
        assertThat(users.findById(u.getId()).orElseThrow().getRole()).isEqualTo(Role.ADMIN);
        mockMvc.perform(as(admin, post("/admin/users/" + u.getId() + "/role")).param("role", "USER"))
                .andExpect(status().is3xxRedirection());
    }
}
