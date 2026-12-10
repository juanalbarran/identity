package com.jarsolutions.identity.directory.infrastructure.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.jarsolutions.identity.AdminConsoleClient;
import com.jarsolutions.identity.IntegrationFixtures;
import com.jarsolutions.identity.IntegrationTest;

@IntegrationTest
class AdminUsersIntegrationTest {

    private static final String PASSWORD = "a long enough password";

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
    void aUserIsCreatedNormalizedAndListed() throws Exception {
        UUID id = AdminConsoleClient.idOf(console.post("/admin/users/new",
                        "username", " Alice ", "email", "Alice@Example.com",
                        "password", PASSWORD, "passwordConfirmation", PASSWORD)
                .andReturn());

        Map<String, Object> stored = jdbc.queryForMap(
                "select tenant_id, username, email, email_verified, enabled, password_hash from users where id = ?", id);
        assertThat(stored).containsEntry("tenant_id", console.tenantId()).containsEntry("username", "alice")
                .containsEntry("email", "alice@example.com").containsEntry("email_verified", false)
                .containsEntry("enabled", true);
        assertThat(passwordEncoder.matches(PASSWORD, (String) stored.get("password_hash"))).isTrue();
        assertThat(console.page("/admin/users")).contains("alice").contains("alice@example.com");
        assertThat(console.page("/admin")).contains("Users");
    }

    @Test
    void eachRuleShowsItsErrorAndThePasswordIsNotEchoed() throws Exception {
        String page = console.post("/admin/users/new",
                        "username", "Not Valid!", "email", "nope", "password", "short", "passwordConfirmation", "other")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("Use lowercase letters, digits, dots, hyphens, and underscores.")
                .contains("Enter a valid email address.")
                .contains("Use 12 to 72 bytes")
                .contains("The passwords do not match.")
                .doesNotContain("value=\"short\"")
                .doesNotContain("value=\"other\"");
    }

    @Test
    void aTakenUsernameAndEmailAreReported() throws Exception {
        console.post("/admin/users/new", "username", "bob", "email", "bob@example.com",
                "password", PASSWORD, "passwordConfirmation", PASSWORD);

        String page = console.post("/admin/users/new", "username", "bob", "email", "bob@example.com",
                        "password", PASSWORD, "passwordConfirmation", PASSWORD)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page).contains("Another user of this tenant has this username.")
                .contains("Another user of this tenant has this email.");
    }

    @Test
    void theEmailIsChangedAndCanBeRemoved() throws Exception {
        UUID id = console.createUser("carol", PASSWORD);

        console.post("/admin/users/" + id + "/edit", "email", "Carol@Example.com")
                .andExpect(redirectedUrl("/admin/users/" + id));
        assertThat(jdbc.queryForObject("select email from users where id = ?", String.class, id))
                .isEqualTo("carol@example.com");

        console.post("/admin/users/" + id + "/edit", "email", "");
        assertThat(jdbc.queryForObject("select email from users where id = ?", String.class, id)).isNull();

        assertThat(console.post("/admin/users/" + id + "/edit", "email", "not an email")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .contains("Enter a valid email address.");
    }

    @Test
    void aUserIsDisabledAndEnabledAgain() throws Exception {
        UUID id = console.createUser("dave", PASSWORD);

        console.post("/admin/users/" + id + "/enabled", "enabled", "false")
                .andExpect(redirectedUrl("/admin/users/" + id));
        assertThat(jdbc.queryForObject("select enabled from users where id = ?", Boolean.class, id)).isFalse();
        assertThat(console.page("/admin/users/" + id)).contains("Disabled").contains("Enable");

        console.post("/admin/users/" + id + "/enabled", "enabled", "true");
        assertThat(jdbc.queryForObject("select enabled from users where id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void anAdministratorSetsANewPassword() throws Exception {
        UUID id = console.createUser("erin", PASSWORD);

        String page = console.post("/admin/users/" + id + "/password",
                        "password", "short", "passwordConfirmation", "short")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(page).contains("Use 12 to 72 bytes").doesNotContain("value=\"short\"");

        console.post("/admin/users/" + id + "/password",
                        "password", "a brand new password", "passwordConfirmation", "a brand new password")
                .andExpect(redirectedUrl("/admin/users/" + id));
        assertThat(passwordEncoder.matches("a brand new password",
                jdbc.queryForObject("select password_hash from users where id = ?", String.class, id))).isTrue();
    }

    @Test
    void accessIsGrantedAndRevokedWithTheUsersRoles() throws Exception {
        UUID userId = console.createUser("frank", PASSWORD);
        UUID applicationId = console.registerConfidentialApplication(
                "client-" + UUID.randomUUID(), "https://app.example.com/callback").getKey();
        assertThat(console.page("/admin/users/" + userId)).contains("Grant").doesNotContain("Revoke");

        console.post("/admin/users/" + userId + "/access/" + applicationId, "granted", "true")
                .andExpect(redirectedUrl("/admin/users/" + userId));
        assertThat(access(userId, applicationId)).isOne();
        assertThat(console.page("/admin/users/" + userId)).contains("Granted").contains("Revoke");

        jdbc.update("insert into roles (id, application_id, name) values (gen_random_uuid(), ?, 'reader')", applicationId);
        jdbc.update("""
                insert into user_roles (user_id, application_id, role_id)
                select ?, ?, id from roles where application_id = ?""", userId, applicationId, applicationId);

        console.post("/admin/users/" + userId + "/access/" + applicationId, "granted", "false");
        assertThat(access(userId, applicationId)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from user_roles where user_id = ?", Long.class, userId))
                .isZero();
    }

    @Test
    void theUserListIsPaged() throws Exception {
        assertThat(console.page("/admin/users")).contains("No users yet.");
        assertThat(console.page("/admin/users?page=7")).doesNotContain("Previous");
    }

    private long access(UUID userId, UUID applicationId) {
        return jdbc.queryForObject(
                "select count(*) from user_application_access where user_id = ? and application_id = ?",
                Long.class, userId, applicationId);
    }
}
