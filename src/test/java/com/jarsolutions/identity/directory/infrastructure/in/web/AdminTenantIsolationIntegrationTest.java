package com.jarsolutions.identity.directory.infrastructure.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.jarsolutions.identity.AdminConsoleClient;
import com.jarsolutions.identity.IntegrationFixtures;
import com.jarsolutions.identity.IntegrationTest;

/**
 * An administrator reaches only their own tenant: every id of another tenant answers
 * 404 Not Found, as an unknown or malformed id does, and changes nothing.
 */
@IntegrationTest
class AdminTenantIsolationIntegrationTest {

    private static final String PASSWORD = "a long enough password";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IntegrationFixtures fixtures;

    @Autowired
    private JdbcTemplate jdbc;

    private AdminConsoleClient me;
    private UUID foreignUser;
    private UUID foreignApplication;
    private UUID myUser;
    private UUID myApplication;

    @BeforeEach
    void setUp() throws Exception {
        AdminConsoleClient other = new AdminConsoleClient(mvc, fixtures);
        foreignUser = other.createUser("victim", PASSWORD);
        foreignApplication = other.registerConfidentialApplication(
                "client-" + UUID.randomUUID(), "https://victim.example.com/callback").getKey();

        me = new AdminConsoleClient(mvc, fixtures);
        myUser = me.createUser("mine", PASSWORD);
        myApplication = me.registerConfidentialApplication(
                "client-" + UUID.randomUUID(), "https://mine.example.com/callback").getKey();
    }

    @Test
    void pagesOfAnotherTenantAreNotFound() throws Exception {
        for (String url : new String[] {
                "/admin/applications/" + foreignApplication,
                "/admin/applications/" + foreignApplication + "/edit",
                "/admin/users/" + foreignUser,
                "/admin/users/" + foreignUser + "/edit",
                "/admin/users/" + foreignUser + "/password",
                "/admin/applications/" + UUID.randomUUID(),
                "/admin/users/not-a-uuid"}) {
            me.get(url).andExpect(status().isNotFound());
        }
        assertThat(me.page("/admin/applications")).doesNotContain("victim.example.com");
        assertThat(me.page("/admin/users")).doesNotContain("victim");
    }

    @Test
    void changesToAnotherTenantAreNotFoundAndChangeNothing() throws Exception {
        Map<String, Object> applicationBefore = jdbc.queryForMap("select * from applications where id = ?",
                foreignApplication);
        Map<String, Object> userBefore = jdbc.queryForMap("select * from users where id = ?", foreignUser);

        me.post("/admin/applications/" + foreignApplication + "/edit", "name", "Mine now", "clientType", "PUBLIC",
                "protocol", "OIDC", "redirectUris", "https://attacker.example.com/callback")
                .andExpect(status().isNotFound());
        me.post("/admin/applications/" + foreignApplication + "/secret").andExpect(status().isNotFound());
        me.post("/admin/users/" + foreignUser + "/edit", "email", "attacker@example.com")
                .andExpect(status().isNotFound());
        me.post("/admin/users/" + foreignUser + "/enabled", "enabled", "false").andExpect(status().isNotFound());
        me.post("/admin/users/" + foreignUser + "/password",
                "password", "attacker password", "passwordConfirmation", "attacker password")
                .andExpect(status().isNotFound());
        me.post("/admin/users/" + foreignUser + "/access/" + myApplication, "granted", "true")
                .andExpect(status().isNotFound());
        me.post("/admin/users/" + myUser + "/access/" + foreignApplication, "granted", "true")
                .andExpect(status().isNotFound());

        assertThat(jdbc.queryForMap("select * from applications where id = ?", foreignApplication))
                .isEqualTo(applicationBefore);
        assertThat(jdbc.queryForMap("select * from users where id = ?", foreignUser)).isEqualTo(userBefore);
        assertThat(jdbc.queryForObject("select count(*) from user_application_access where user_id in (?, ?)",
                Long.class, foreignUser, myUser)).isZero();
    }

    @Test
    void theManagementPagesNeedAnAdministratorAndACsrfToken() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(redirectedUrl("/admin/login"));
        mvc.perform(get("/admin/applications/new")).andExpect(redirectedUrl("/admin/login"));
        mvc.perform(post("/admin/users/" + myUser + "/enabled").session(me.session()).param("enabled", "false"))
                .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("select enabled from users where id = ?", Boolean.class, myUser)).isTrue();
    }
}
