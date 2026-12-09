package com.jarsolutions.identity.authentication.infrastructure.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import com.jarsolutions.identity.IntegrationFixtures;
import com.jarsolutions.identity.IntegrationTest;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.ApplicationEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.TenantAdministratorEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.TenantEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.UserEntity;

@IntegrationTest
class AdminSignInIntegrationTest {

    private static final String PASSWORD = "admin password 123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IntegrationFixtures fixtures;

    @Test
    void administratorSignsInAndSeesTheirTenant() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        TenantAdministratorEntity administrator = fixtures.administrator(tenant, PASSWORD);
        MockHttpSession browser = new MockHttpSession();

        mvc.perform(get("/admin").session(browser)).andExpect(redirectedUrl("/admin/login"));

        signIn(browser, administrator.getUsername(), PASSWORD).andExpect(redirectedUrl("http://localhost/admin?continue"));

        mvc.perform(get("/admin").session(browser))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString(tenant.getName())))
                .andExpect(content().string(Matchers.containsString(administrator.getUsername())));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        TenantAdministratorEntity administrator = fixtures.administrator(fixtures.tenant(), PASSWORD);

        signIn(new MockHttpSession(), administrator.getUsername(), "wrong")
                .andExpect(redirectedUrl("/admin/login?error"));
    }

    @Test
    void userSessionDoesNotOpenTheAdminConsole() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.publicApplication(tenant, true);
        UserEntity user = fixtures.user(tenant, "kim", PASSWORD);
        fixtures.grantAccess(user, application);
        MockHttpSession browser = new MockHttpSession();
        signInAsUser(browser, application, "kim");

        mvc.perform(get("/admin").session(browser)).andExpect(redirectedUrl("/admin/login"));
    }

    @Test
    void adminSessionDoesNotSatisfyAnAuthorizationRequest() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.publicApplication(tenant, true);
        TenantAdministratorEntity administrator = fixtures.administrator(tenant, PASSWORD);
        MockHttpSession browser = new MockHttpSession();
        signIn(browser, administrator.getUsername(), PASSWORD);

        mvc.perform(authorize(browser, application)).andExpect(redirectedUrl("/login"));
    }

    @Test
    void adminSignOutKeepsTheUserSession() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.publicApplication(tenant, true);
        UserEntity user = fixtures.user(tenant, "lee", PASSWORD);
        fixtures.grantAccess(user, application);
        TenantAdministratorEntity administrator = fixtures.administrator(tenant, PASSWORD);
        MockHttpSession browser = new MockHttpSession();
        signInAsUser(browser, application, "lee");
        signIn(browser, administrator.getUsername(), PASSWORD);

        mvc.perform(post("/admin/logout").session(browser).with(csrf()))
                .andExpect(redirectedUrl("/admin/login?logout"));

        mvc.perform(get("/admin").session(browser)).andExpect(redirectedUrl("/admin/login"));
        String redirect = mvc.perform(authorize(browser, application)).andReturn().getResponse().getRedirectedUrl();
        assertThat(redirect).startsWith(IntegrationFixtures.REDIRECT_URI).contains("code=");
    }

    private org.springframework.test.web.servlet.ResultActions signIn(
            MockHttpSession browser, String username, String password) throws Exception {
        return mvc.perform(post("/admin/login")
                .session(browser)
                .with(csrf())
                .param("username", username)
                .param("password", password));
    }

    private void signInAsUser(MockHttpSession browser, ApplicationEntity application, String username)
            throws Exception {
        mvc.perform(authorize(browser, application)).andExpect(redirectedUrl("/login"));
        String resume = mvc.perform(post("/login").session(browser).with(csrf())
                        .param("username", username).param("password", PASSWORD))
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(resume).contains("/oauth2/authorize");
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder authorize(
            MockHttpSession browser, ApplicationEntity application) {
        return get("/oauth2/authorize")
                .session(browser)
                .accept(MediaType.TEXT_HTML)
                .queryParam("response_type", "code")
                .queryParam("client_id", application.getClientId())
                .queryParam("redirect_uri", IntegrationFixtures.REDIRECT_URI)
                .queryParam("scope", "openid")
                .queryParam("code_challenge", "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM")
                .queryParam("code_challenge_method", "S256");
    }
}
