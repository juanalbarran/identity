package com.jarsolutions.identity.administrator.infrastructure.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jarsolutions.identity.IntegrationFixtures;
import com.jarsolutions.identity.IntegrationTest;

@IntegrationTest
@TestPropertySource(properties = "identity.admin.registration-enabled=true")
class AdminRegistrationIntegrationTest {

    private static final String PASSWORD = "a long enough password";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IntegrationFixtures fixtures;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void registrationCreatesTheTenantAndAdministratorAndSignsIn() throws Exception {
        String tenantName = "Acme " + UUID.randomUUID();
        String username = "ana-" + UUID.randomUUID();
        MockHttpSession browser = new MockHttpSession();
        String sessionIdBefore = browser.getId();

        register(browser, tenantName, username, "Ana@Example.com", PASSWORD, PASSWORD)
                .andExpect(redirectedUrl("/admin"));

        Map<String, Object> stored = jdbc.queryForMap("""
                select t.name, a.email, a.password_hash, a.enabled
                from tenant_administrators a join tenants t on t.id = a.tenant_id
                where a.username = ?""", username);
        assertThat(stored.get("name")).isEqualTo(tenantName);
        assertThat(stored.get("email")).isEqualTo("ana@example.com");
        assertThat((String) stored.get("password_hash")).startsWith("{bcrypt}").doesNotContain(PASSWORD);
        assertThat(stored.get("enabled")).isEqualTo(true);
        assertThat(browser.getId()).as("session id changed").isNotEqualTo(sessionIdBefore);

        mvc.perform(get("/admin").session(browser))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString(tenantName)));

        // Sign out, then sign in again with the chosen password
        mvc.perform(post("/admin/logout").session(browser).with(csrf()));
        mvc.perform(post("/admin/login").session(browser).with(csrf())
                        .param("username", username).param("password", PASSWORD))
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    void eachValidationRuleShowsItsErrorAndThePasswordIsNotEchoed() throws Exception {
        String page = register(new MockHttpSession(), "ab", "Not Valid!", "nope", "short", "different")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("Use 3 to 100 characters.")
                .contains("Use lowercase letters, digits, dots, hyphens, and underscores.")
                .contains("Enter a valid email address.")
                .contains("Use 12 to 72 bytes")
                .contains("The passwords do not match.")
                .doesNotContain("value=\"short\"")
                .doesNotContain("value=\"different\"");
    }

    @Test
    void takenTenantNameAndUsernameAreReported() throws Exception {
        var tenant = fixtures.tenant();
        var administrator = fixtures.administrator(tenant, PASSWORD);

        String page = register(new MockHttpSession(), tenant.getName(), administrator.getUsername(),
                        "x@example.com", PASSWORD, PASSWORD)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page).contains("This tenant name is already taken.").contains("This username is already taken.");
    }

    @Test
    void requestWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(form(post("/admin/register"), "Acme " + UUID.randomUUID(), "ana-" + UUID.randomUUID(),
                        "a@example.com", PASSWORD, PASSWORD))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginPageLinksToRegistration() throws Exception {
        mvc.perform(get("/admin/login"))
                .andExpect(content().string(Matchers.containsString("/admin/register")));
        mvc.perform(get("/admin/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Create an account")));
    }

    @Test
    void signedInAdministratorIsSentToTheConsole() throws Exception {
        MockHttpSession browser = new MockHttpSession();
        register(browser, "Acme " + UUID.randomUUID(), "ana-" + UUID.randomUUID(), "a@example.com",
                PASSWORD, PASSWORD);

        mvc.perform(get("/admin/register").session(browser)).andExpect(redirectedUrl("/admin"));
    }

    private ResultActions register(MockHttpSession browser, String tenantName, String username, String email,
            String password, String confirmation) throws Exception {
        return mvc.perform(form(post("/admin/register").session(browser).with(csrf()),
                tenantName, username, email, password, confirmation));
    }

    private static MockHttpServletRequestBuilder form(MockHttpServletRequestBuilder request, String tenantName,
            String username, String email, String password, String confirmation) {
        return request
                .param("tenantName", tenantName)
                .param("username", username)
                .param("email", email)
                .param("password", password)
                .param("passwordConfirmation", confirmation);
    }
}
