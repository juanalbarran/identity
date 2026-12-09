package com.jarsolutions.identity.authentication.infrastructure.in.oauth2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import com.jarsolutions.identity.IntegrationFixtures;
import com.jarsolutions.identity.IntegrationTest;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.ApplicationEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.TenantEntity;
import com.jarsolutions.identity.directory.infrastructure.out.persistence.UserEntity;

import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class AuthorizationServerIntegrationTest {

    private static final String PASSWORD = "correct horse battery staple";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IntegrationFixtures fixtures;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JdbcTemplate jdbc;

    private final JsonMapper json = JsonMapper.builder().build();

    // Full flow

    @Test
    void authorizationCodeFlowIssuesTokensDescribingTheUser() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.publicApplication(tenant, true);
        UserEntity alice = fixtures.user(tenant, "alice", PASSWORD);
        fixtures.grantAccess(alice, application);
        fixtures.assignRole(alice, application, "notes:write", "notes:read");

        AuthorizationFlow flow = new AuthorizationFlow(mvc, new MockHttpSession(), application.getClientId());
        String code = flow.signInAndGetCode("alice", PASSWORD);
        assertThat(code).isNotNull();

        Map<String, Object> tokens = exchangePublic(application, code, flow);

        Jwt accessToken = jwtDecoder.decode((String) tokens.get("access_token"));
        assertThat(accessToken.getSubject()).isEqualTo(alice.getId().toString());
        assertThat(accessToken.getClaimAsString("tenant_id")).isEqualTo(tenant.getId().toString());
        assertThat(accessToken.getClaimAsString("preferred_username")).isEqualTo("alice");
        assertThat(accessToken.getClaimAsStringList("permissions")).containsExactly("notes:read", "notes:write");
        assertThat(accessToken.getIssuer()).hasToString("http://localhost");

        Jwt idToken = jwtDecoder.decode((String) tokens.get("id_token"));
        assertThat(idToken.getSubject()).isEqualTo(alice.getId().toString());
        assertThat(idToken.getClaimAsString("tenant_id")).isEqualTo(tenant.getId().toString());
        assertThat(idToken.getClaims()).doesNotContainKey("permissions");
        assertThat(idToken.getAudience()).containsExactly(application.getClientId());

        // Public clients get no refresh token
        assertThat(tokens).doesNotContainKey("refresh_token");

        // The authorization is stored by the JDBC service under the user's id
        String principalName = jdbc.queryForObject(
                "select principal_name from oauth2_authorization where registered_client_id = ?",
                String.class, application.getId().toString());
        assertThat(principalName).isEqualTo(alice.getId().toString());

        // User info
        mvc.perform(get("/userinfo").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.get("access_token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sub").value(alice.getId().toString()))
                .andExpect(jsonPath("$.preferred_username").value("alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.email_verified").value(true));
    }

    @Test
    void refreshTokensAreRotated() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.confidentialApplication(tenant, "s3cret");
        UserEntity bob = fixtures.user(tenant, "bob", PASSWORD);
        fixtures.grantAccess(bob, application);

        AuthorizationFlow flow = new AuthorizationFlow(mvc, new MockHttpSession(), application.getClientId());
        String code = flow.signInAndGetCode("bob", PASSWORD);

        Map<String, Object> tokens = tokenRequest(post("/oauth2/token")
                .with(httpBasic(application.getClientId(), "s3cret"))
                .param("grant_type", "authorization_code")
                .param("code", code)
                .param("redirect_uri", IntegrationFixtures.REDIRECT_URI)
                .param("code_verifier", flow.codeVerifier()));
        String firstRefreshToken = (String) tokens.get("refresh_token");
        assertThat(firstRefreshToken).isNotBlank();

        Map<String, Object> refreshed = tokenRequest(post("/oauth2/token")
                .with(httpBasic(application.getClientId(), "s3cret"))
                .param("grant_type", "refresh_token")
                .param("refresh_token", firstRefreshToken));
        assertThat(refreshed.get("refresh_token")).isNotNull().isNotEqualTo(firstRefreshToken);
        assertThat(jwtDecoder.decode((String) refreshed.get("access_token")).getSubject())
                .isEqualTo(bob.getId().toString());

        // The old refresh token no longer works
        mvc.perform(post("/oauth2/token")
                        .with(httpBasic(application.getClientId(), "s3cret"))
                        .param("grant_type", "refresh_token")
                        .param("refresh_token", firstRefreshToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    // Rejections

    @Test
    void unknownUserAndWrongPasswordShowTheSameMessage() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.publicApplication(tenant, true);
        fixtures.grantAccess(fixtures.user(tenant, "carol", PASSWORD), application);

        assertThat(rejectionMessage(application, "carol", "wrong password")).contains("Invalid username or password.");
        assertThat(rejectionMessage(application, "nobody", PASSWORD)).contains("Invalid username or password.");
    }

    @Test
    void disabledUserCannotSignIn() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.publicApplication(tenant, true);
        UserEntity dave = fixtures.user(tenant, "dave", PASSWORD);
        fixtures.grantAccess(dave, application);
        fixtures.disable(dave);

        assertThat(rejectionMessage(application, "dave", PASSWORD)).contains("This account is disabled.");
    }

    @Test
    void userWithoutAccessCannotSignIn() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.publicApplication(tenant, true);
        fixtures.user(tenant, "erin", PASSWORD);

        assertThat(rejectionMessage(application, "erin", PASSWORD)).contains("This account cannot sign in to");
    }

    @Test
    void userOfAnotherTenantWithTheSameUsernameCannotSignIn() throws Exception {
        TenantEntity tenantA = fixtures.tenant();
        TenantEntity tenantB = fixtures.tenant();
        ApplicationEntity applicationA = fixtures.publicApplication(tenantA, true);
        fixtures.grantAccess(fixtures.user(tenantA, "frank", PASSWORD), applicationA);
        fixtures.user(tenantB, "frank", "tenant B password");

        assertThat(rejectionMessage(applicationA, "frank", "tenant B password"))
                .contains("Invalid username or password.");
    }

    @Test
    void unknownClientShowsTheErrorPage() throws Exception {
        mvc.perform(get("/oauth2/authorize")
                        .accept(MediaType.TEXT_HTML)
                        .queryParam("response_type", "code")
                        .queryParam("client_id", "no-such-client")
                        .queryParam("redirect_uri", IntegrationFixtures.REDIRECT_URI))
                .andExpect(status().isBadRequest());

        // MockMvc does not forward to the error page, so render it as the container would
        mvc.perform(get("/error").accept(MediaType.TEXT_HTML).requestAttr("jakarta.servlet.error.status_code", 400))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("This request cannot be completed")));
    }

    @Test
    void unregisteredRedirectUriIsRefused() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.publicApplication(tenant, true);

        AuthorizationFlow flow = new AuthorizationFlow(mvc, new MockHttpSession(), application.getClientId());
        assertThat(flow.authorize("http://evil.example/callback")).isEqualTo("status:400");
    }

    @Test
    void loginPageWithoutAnAuthorizationRequestAsksToStartFromAnApplication() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sign in from the application")));
    }

    // Sessions and Single Sign-On (SSO)

    @Test
    void singleSignOnAcrossApplicationsOfTheSameTenant() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity first = fixtures.publicApplication(tenant, true);
        ApplicationEntity second = fixtures.publicApplication(tenant, true);
        UserEntity grace = fixtures.user(tenant, "grace", PASSWORD);
        fixtures.grantAccess(grace, first);
        fixtures.grantAccess(grace, second);
        MockHttpSession browser = new MockHttpSession();

        assertThat(new AuthorizationFlow(mvc, browser, first.getClientId()).signInAndGetCode("grace", PASSWORD))
                .isNotNull();

        String redirect = new AuthorizationFlow(mvc, browser, second.getClientId()).authorize();
        assertThat(AuthorizationFlow.code(redirect)).as("code without signing in again").isNotNull();
    }

    @Test
    void applicationWithSingleSignOnDisabledAsksForCredentialsAgain() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity first = fixtures.publicApplication(tenant, true);
        ApplicationEntity noSso = fixtures.publicApplication(tenant, false);
        UserEntity heidi = fixtures.user(tenant, "heidi", PASSWORD);
        fixtures.grantAccess(heidi, first);
        fixtures.grantAccess(heidi, noSso);
        MockHttpSession browser = new MockHttpSession();

        new AuthorizationFlow(mvc, browser, first.getClientId()).signInAndGetCode("heidi", PASSWORD);

        AuthorizationFlow second = new AuthorizationFlow(mvc, browser, noSso.getClientId());
        assertThat(second.authorize()).isEqualTo(AuthorizationFlow.LOGIN_PAGE);
        assertThat(AuthorizationFlow.code(second.follow(second.signIn("heidi", PASSWORD)))).isNotNull();

        // The same application again reuses its own session
        assertThat(AuthorizationFlow.code(second.authorize())).isNotNull();
    }

    @Test
    void sessionOfOneTenantDoesNotSignInToAnotherTenant() throws Exception {
        TenantEntity tenantA = fixtures.tenant();
        TenantEntity tenantB = fixtures.tenant();
        ApplicationEntity applicationA = fixtures.publicApplication(tenantA, true);
        ApplicationEntity applicationB = fixtures.publicApplication(tenantB, true);
        fixtures.grantAccess(fixtures.user(tenantA, "ivan", PASSWORD), applicationA);
        fixtures.grantAccess(fixtures.user(tenantB, "ivan", PASSWORD), applicationB);
        MockHttpSession browser = new MockHttpSession();

        new AuthorizationFlow(mvc, browser, applicationA.getClientId()).signInAndGetCode("ivan", PASSWORD);

        assertThat(new AuthorizationFlow(mvc, browser, applicationB.getClientId()).authorize())
                .isEqualTo(AuthorizationFlow.LOGIN_PAGE);
    }

    @Test
    void sessionOfADisabledUserIsNotReused() throws Exception {
        TenantEntity tenant = fixtures.tenant();
        ApplicationEntity application = fixtures.publicApplication(tenant, true);
        UserEntity judy = fixtures.user(tenant, "judy", PASSWORD);
        fixtures.grantAccess(judy, application);
        MockHttpSession browser = new MockHttpSession();

        new AuthorizationFlow(mvc, browser, application.getClientId()).signInAndGetCode("judy", PASSWORD);
        fixtures.disable(judy);

        assertThat(new AuthorizationFlow(mvc, browser, application.getClientId()).authorize())
                .isEqualTo(AuthorizationFlow.LOGIN_PAGE);
    }

    // Metadata endpoints

    @Test
    void discoveryAndKeySetArePublished() throws Exception {
        mvc.perform(get("/.well-known/openid-configuration"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issuer").value("http://localhost"))
                .andExpect(jsonPath("$.userinfo_endpoint").value("http://localhost/userinfo"))
                .andExpect(jsonPath("$.end_session_endpoint").value("http://localhost/connect/logout"));

        String keySet = mvc.perform(get("/oauth2/jwks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andReturn().getResponse().getContentAsString();
        assertThat(keySet).doesNotContain("\"d\"").doesNotContain("\"p\"");
    }

    private String rejectionMessage(ApplicationEntity application, String username, String password) throws Exception {
        MockHttpSession browser = new MockHttpSession();
        AuthorizationFlow flow = new AuthorizationFlow(mvc, browser, application.getClientId());
        assertThat(flow.authorize()).isEqualTo(AuthorizationFlow.LOGIN_PAGE);
        assertThat(flow.signIn(username, password)).isEqualTo("/login?error");
        return mvc.perform(get("/login").queryParam("error", "").session(browser))
                .andReturn().getResponse().getContentAsString();
    }

    private Map<String, Object> exchangePublic(ApplicationEntity application, String code, AuthorizationFlow flow)
            throws Exception {
        return tokenRequest(post("/oauth2/token")
                .param("grant_type", "authorization_code")
                .param("client_id", application.getClientId())
                .param("code", code)
                .param("redirect_uri", IntegrationFixtures.REDIRECT_URI)
                .param("code_verifier", flow.codeVerifier()));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> tokenRequest(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request) throws Exception {
        String body = mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readValue(body, Map.class);
    }
}
