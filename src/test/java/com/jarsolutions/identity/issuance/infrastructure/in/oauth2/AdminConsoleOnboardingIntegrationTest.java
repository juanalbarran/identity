package com.jarsolutions.identity.issuance.infrastructure.in.oauth2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jarsolutions.identity.AdminConsoleClient;
import com.jarsolutions.identity.IntegrationFixtures;
import com.jarsolutions.identity.IntegrationTest;

import tools.jackson.databind.json.JsonMapper;

/**
 * A new tenant sets up everything through the admin console: an application, a user
 * and the user's access. The user then signs in through the application, and is
 * refused once the administrator disables them or revokes their access.
 */
@IntegrationTest
class AdminConsoleOnboardingIntegrationTest {

    private static final String PASSWORD = "the user's own password";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IntegrationFixtures fixtures;

    @Autowired
    private JwtDecoder jwtDecoder;

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void aUserCreatedInTheConsoleSignsInUntilDisabled() throws Exception {
        AdminConsoleClient console = new AdminConsoleClient(mvc, fixtures);
        String clientId = "client-" + UUID.randomUUID();
        var application = console.registerConfidentialApplication(clientId, IntegrationFixtures.REDIRECT_URI);
        String secret = application.getValue();
        UUID userId = console.createUser("grace", PASSWORD);

        // Without access, sign-in is refused
        AuthorizationFlow refused = new AuthorizationFlow(mvc, new MockHttpSession(), clientId);
        assertThat(refused.authorize()).isEqualTo(AuthorizationFlow.LOGIN_PAGE);
        assertThat(refused.signIn("grace", PASSWORD)).isEqualTo("/login?error");

        console.post("/admin/users/" + userId + "/access/" + application.getKey(), "granted", "true");
        AuthorizationFlow flow = new AuthorizationFlow(mvc, new MockHttpSession(), clientId);
        String code = flow.signInAndGetCode("grace", PASSWORD);
        Map<String, Object> tokens = tokens(post("/oauth2/token")
                .with(httpBasic(clientId, secret))
                .param("grant_type", "authorization_code")
                .param("code", code)
                .param("redirect_uri", IntegrationFixtures.REDIRECT_URI)
                .param("code_verifier", flow.codeVerifier()));
        assertThat(jwtDecoder.decode((String) tokens.get("access_token")).getSubject()).isEqualTo(userId.toString());
        assertThat(jwtDecoder.decode((String) tokens.get("access_token")).getClaimAsString("tenant_id"))
                .isEqualTo(console.tenantId().toString());

        console.post("/admin/users/" + userId + "/enabled", "enabled", "false");

        // The refresh token no longer gives new tokens, and sign-in is refused
        mvc.perform(post("/oauth2/token")
                        .with(httpBasic(clientId, secret))
                        .param("grant_type", "refresh_token")
                        .param("refresh_token", (String) tokens.get("refresh_token")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_grant"));
        AuthorizationFlow afterDisabling = new AuthorizationFlow(mvc, new MockHttpSession(), clientId);
        assertThat(afterDisabling.authorize()).isEqualTo(AuthorizationFlow.LOGIN_PAGE);
        assertThat(afterDisabling.signIn("grace", PASSWORD)).isEqualTo("/login?error");
    }

    @Test
    void aRefreshTokenStopsWorkingWhenAccessIsRevoked() throws Exception {
        AdminConsoleClient console = new AdminConsoleClient(mvc, fixtures);
        String clientId = "client-" + UUID.randomUUID();
        var application = console.registerConfidentialApplication(clientId, IntegrationFixtures.REDIRECT_URI);
        UUID userId = console.createUser("heidi", PASSWORD);
        console.post("/admin/users/" + userId + "/access/" + application.getKey(), "granted", "true");
        AuthorizationFlow flow = new AuthorizationFlow(mvc, new MockHttpSession(), clientId);
        String code = flow.signInAndGetCode("heidi", PASSWORD);
        Map<String, Object> tokens = tokens(post("/oauth2/token")
                .with(httpBasic(clientId, application.getValue()))
                .param("grant_type", "authorization_code")
                .param("code", code)
                .param("redirect_uri", IntegrationFixtures.REDIRECT_URI)
                .param("code_verifier", flow.codeVerifier()));

        console.post("/admin/users/" + userId + "/access/" + application.getKey(), "granted", "false");

        mvc.perform(post("/oauth2/token")
                        .with(httpBasic(clientId, application.getValue()))
                        .param("grant_type", "refresh_token")
                        .param("refresh_token", (String) tokens.get("refresh_token")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    @Test
    void aRegeneratedSecretReplacesTheOldOneAtTheTokenEndpoint() throws Exception {
        AdminConsoleClient console = new AdminConsoleClient(mvc, fixtures);
        String clientId = "client-" + UUID.randomUUID();
        var application = console.registerConfidentialApplication(clientId, IntegrationFixtures.REDIRECT_URI);

        String newSecret = (String) console.post("/admin/applications/" + application.getKey() + "/secret")
                .andReturn().getFlashMap().get("clientSecret");

        // An unsupported grant type answers after client authentication, so it tells the two apart
        mvc.perform(post("/oauth2/token").with(httpBasic(clientId, application.getValue()))
                        .param("grant_type", "client_credentials"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/oauth2/token").with(httpBasic(clientId, newSecret))
                        .param("grant_type", "client_credentials"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anEditedRedirectUriTakesEffectAtOnce() throws Exception {
        AdminConsoleClient console = new AdminConsoleClient(mvc, fixtures);
        String clientId = "client-" + UUID.randomUUID();
        var application = console.registerConfidentialApplication(clientId, IntegrationFixtures.REDIRECT_URI);
        AuthorizationFlow flow = new AuthorizationFlow(mvc, new MockHttpSession(), clientId);
        assertThat(flow.authorize("https://new.example.com/callback")).isEqualTo("status:400");

        console.post("/admin/applications/" + application.getKey() + "/edit",
                "name", "App " + clientId, "clientType", "CONFIDENTIAL", "protocol", "OIDC", "ssoEnabled", "true",
                "redirectUris", "https://new.example.com/callback");

        assertThat(flow.authorize("https://new.example.com/callback")).isEqualTo(AuthorizationFlow.LOGIN_PAGE);
        assertThat(flow.authorize(IntegrationFixtures.REDIRECT_URI)).isEqualTo("status:400");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> tokens(MockHttpServletRequestBuilder request) throws Exception {
        String body = mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readValue(body, Map.class);
    }
}
