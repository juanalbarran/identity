package com.jarsolutions.identity.directory.infrastructure.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jarsolutions.identity.AdminConsoleClient;
import com.jarsolutions.identity.IntegrationFixtures;
import com.jarsolutions.identity.IntegrationTest;

@IntegrationTest
class AdminApplicationsIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IntegrationFixtures fixtures;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private AdminConsoleClient console;

    @BeforeEach
    void signIn() throws Exception {
        console = new AdminConsoleClient(mvc, fixtures);
    }

    @Test
    void aConfidentialClientIsRegisteredAndItsSecretShownOnlyOnce() throws Exception {
        String clientId = clientId();
        MvcResult result = console.post("/admin/applications/new",
                        "clientId", clientId, "name", "Notes", "clientType", "CONFIDENTIAL", "protocol", "OIDC",
                        "ssoEnabled", "true",
                        "redirectUris", "https://notes.example.com/callback\r\n\r\nhttp://127.0.0.1:3000/callback",
                        "postLogoutRedirectUris", "https://notes.example.com/")
                .andReturn();
        UUID id = AdminConsoleClient.idOf(result);
        String secret = (String) result.getFlashMap().get("clientSecret");

        Map<String, Object> stored = jdbc.queryForMap(
                "select tenant_id, name, client_type, protocol, sso_enabled, service_to_service_enabled, client_secret_hash"
                        + " from applications where client_id = ?", clientId);
        assertThat(stored.get("tenant_id")).isEqualTo(console.tenantId());
        assertThat(stored.get("name")).isEqualTo("Notes");
        assertThat(stored.get("sso_enabled")).isEqualTo(true);
        assertThat(stored.get("service_to_service_enabled")).isEqualTo(false);
        assertThat(passwordEncoder.matches(secret, (String) stored.get("client_secret_hash"))).isTrue();
        assertThat(jdbc.queryForList("select type || ' ' || uri from application_redirect_uris where application_id = ?",
                String.class, id)).containsExactlyInAnyOrder(
                "REDIRECT https://notes.example.com/callback", "REDIRECT http://127.0.0.1:3000/callback",
                "POST_LOGOUT https://notes.example.com/");

        // The flash attribute, kept in the session, reaches the next page only
        assertThat(secret).isNotBlank();
        var firstView = console.get("/admin/applications/" + id).andReturn().getResponse();
        assertThat(firstView.getContentAsString())
                .contains(secret).contains("will not be shown again").contains("Application registered.");
        assertThat(firstView.getHeader("Cache-Control")).contains("no-store");
        assertThat(console.page("/admin/applications/" + id)).doesNotContain(secret).contains(clientId);
        assertThat(console.page("/admin/applications")).contains("Notes").contains(clientId);
    }

    @Test
    void eachRuleShowsItsErrorAndNothingIsStored() throws Exception {
        String page = console.post("/admin/applications/new",
                        "clientId", "Not Valid", "name", "  ", "clientType", "SOMETHING", "protocol", "OAUTH2",
                        "ssoEnabled", "true",
                        "redirectUris", "http://app.example.com/callback\nhttps://ok.example.com/cb",
                        "postLogoutRedirectUris", "https://app.example.com/#bye")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("Use lowercase letters, digits, dots, hyphens, and underscores.")
                .contains("Enter a name.")
                .contains("Choose a client type.")
                .contains("Single Sign-On (SSO) requires OpenID Connect (OIDC).")
                .contains("Use https, or http on 127.0.0.1, [::1] or localhost: http://app.example.com/callback")
                .contains("A redirect URI cannot have a fragment (#): https://app.example.com/#bye");
        assertThat(jdbc.queryForObject("select count(*) from applications where tenant_id = ?", Long.class,
                console.tenantId())).isZero();
    }

    @Test
    void aTakenClientIdAndNameAreReported() throws Exception {
        String clientId = clientId();
        console.registerConfidentialApplication(clientId, "https://app.example.com/callback");

        String page = console.post("/admin/applications/new",
                        "clientId", clientId, "name", "App " + clientId, "clientType", "PUBLIC", "protocol", "OIDC",
                        "redirectUris", "https://app.example.com/callback")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page).contains("This client id is already taken.")
                .contains("Another application of this tenant has this name.");
    }

    @Test
    void editingChangesTheSettingsAndAPublicClientLosesItsSecret() throws Exception {
        String clientId = clientId();
        UUID id = console.registerConfidentialApplication(clientId, "https://app.example.com/callback").getKey();
        assertThat(console.page("/admin/applications/" + id + "/edit"))
                .contains("https://app.example.com/callback").contains(clientId);

        MvcResult result = console.post("/admin/applications/" + id + "/edit",
                        "clientId", "ignored-" + clientId, "name", "Browser app", "clientType", "PUBLIC",
                        "protocol", "OAUTH2", "redirectUris", "http://localhost:5173/callback")
                .andReturn();

        assertThat(result.getResponse().getRedirectedUrl()).isEqualTo("/admin/applications/" + id);
        assertThat((Map<String, Object>) result.getFlashMap()).doesNotContainKey("clientSecret");
        Map<String, Object> stored = jdbc.queryForMap(
                "select client_id, name, client_type, protocol, sso_enabled, client_secret_hash from applications where id = ?",
                id);
        assertThat(stored).containsEntry("client_id", clientId).containsEntry("name", "Browser app")
                .containsEntry("client_type", "PUBLIC").containsEntry("protocol", "OAUTH2")
                .containsEntry("sso_enabled", false);
        assertThat(stored.get("client_secret_hash")).isNull();
        assertThat(jdbc.queryForList("select uri from application_redirect_uris where application_id = ?",
                String.class, id)).containsExactly("http://localhost:5173/callback");
    }

    @Test
    void aClientThatBecomesConfidentialGetsANewSecret() throws Exception {
        UUID id = AdminConsoleClient.idOf(console.post("/admin/applications/new",
                "clientId", clientId(), "name", "App", "clientType", "PUBLIC", "protocol", "OIDC",
                "redirectUris", "https://app.example.com/callback").andReturn());

        MvcResult result = console.post("/admin/applications/" + id + "/edit",
                "name", "App", "clientType", "CONFIDENTIAL", "protocol", "OIDC",
                "redirectUris", "https://app.example.com/callback").andReturn();

        String secret = (String) result.getFlashMap().get("clientSecret");
        assertThat(secret).isNotBlank();
        assertThat(passwordEncoder.matches(secret, jdbc.queryForObject(
                "select client_secret_hash from applications where id = ?", String.class, id))).isTrue();
    }

    @Test
    void regeneratingTheSecretReplacesTheOldOne() throws Exception {
        var registered = console.registerConfidentialApplication(clientId(), "https://app.example.com/callback");

        MvcResult result = console.post("/admin/applications/" + registered.getKey() + "/secret").andReturn();

        String secret = (String) result.getFlashMap().get("clientSecret");
        String hash = jdbc.queryForObject("select client_secret_hash from applications where id = ?", String.class,
                registered.getKey());
        assertThat(passwordEncoder.matches(secret, hash)).isTrue();
        assertThat(passwordEncoder.matches(registered.getValue(), hash)).isFalse();
    }

    private static String clientId() {
        return "client-" + UUID.randomUUID();
    }
}
