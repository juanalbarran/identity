package com.jarsolutions.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import java.util.Map;
import java.util.UUID;

import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * A browser signed in to the admin console as an administrator of a new tenant. Forms
 * are posted with a Cross-Site Request Forgery (CSRF) token.
 */
public class AdminConsoleClient {

    private static final String PASSWORD = "admin password 123";

    private final MockMvc mvc;
    private final MockHttpSession session = new MockHttpSession();
    private final UUID tenantId;

    public AdminConsoleClient(MockMvc mvc, IntegrationFixtures fixtures) throws Exception {
        this.mvc = mvc;
        var tenant = fixtures.tenant();
        this.tenantId = tenant.getId();
        var administrator = fixtures.administrator(tenant, PASSWORD);
        String redirect = mvc.perform(MockMvcRequestBuilders.post("/admin/login").session(session).with(csrf())
                        .param("username", administrator.getUsername())
                        .param("password", PASSWORD))
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(redirect).as("administrator sign-in").matches(".*/admin(\\?continue)?");
    }

    public UUID tenantId() {
        return tenantId;
    }

    public MockHttpSession session() {
        return session;
    }

    public ResultActions get(String url) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url).session(session));
    }

    /** Posts a form; {@code params} are name and value pairs. */
    public ResultActions post(String url, String... params) throws Exception {
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(url).session(session).with(csrf());
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        return mvc.perform(request);
    }

    /** The page's HTML. */
    public String page(String url) throws Exception {
        return get(url).andReturn().getResponse().getContentAsString();
    }

    /**
     * Registers a confidential OpenID Connect (OIDC) application with Single Sign-On (SSO)
     * through the form.
     *
     * @return the new application's id and its secret
     */
    public Map.Entry<UUID, String> registerConfidentialApplication(String clientId, String redirectUri)
            throws Exception {
        MvcResult result = post("/admin/applications/new",
                "clientId", clientId, "name", "App " + clientId, "clientType", "CONFIDENTIAL", "protocol", "OIDC",
                "ssoEnabled", "true", "redirectUris", redirectUri, "postLogoutRedirectUris", "")
                .andReturn();
        return Map.entry(idOf(result), (String) result.getFlashMap().get("clientSecret"));
    }

    /** Creates a user through the form; returns their id. */
    public UUID createUser(String username, String password) throws Exception {
        return idOf(post("/admin/users/new", "username", username, "email", "",
                "password", password, "passwordConfirmation", password).andReturn());
    }

    /** The id at the end of the address the request redirected to. */
    public static UUID idOf(MvcResult result) {
        String redirect = result.getResponse().getRedirectedUrl();
        assertThat(redirect).as("redirect after a successful form").isNotNull();
        return UUID.fromString(redirect.substring(redirect.lastIndexOf('/') + 1));
    }
}
