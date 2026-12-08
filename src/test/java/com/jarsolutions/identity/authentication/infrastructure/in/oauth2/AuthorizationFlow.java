package com.jarsolutions.identity.authentication.infrastructure.in.oauth2;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;

import com.jarsolutions.identity.IntegrationFixtures;

/**
 * Drives the authorization code flow with Proof Key for Code Exchange (PKCE) through
 * MockMvc, as a browser (one session) and an application would.
 */
class AuthorizationFlow {

    static final String LOGIN_PAGE = "/login";

    private final MockMvc mvc;
    private final MockHttpSession session;
    private final String clientId;
    private final String codeVerifier;

    AuthorizationFlow(MockMvc mvc, MockHttpSession session, String clientId) {
        this.mvc = mvc;
        this.session = session;
        this.clientId = clientId;
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        this.codeVerifier = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    /** Opens the authorization endpoint in the browser; returns where it redirects. */
    String authorize() throws Exception {
        return authorize(IntegrationFixtures.REDIRECT_URI);
    }

    String authorize(String redirectUri) throws Exception {
        MockHttpServletResponse response = mvc.perform(get("/oauth2/authorize")
                        .session(session)
                        .accept(MediaType.TEXT_HTML)
                        .queryParam("response_type", "code")
                        .queryParam("client_id", clientId)
                        .queryParam("redirect_uri", redirectUri)
                        .queryParam("scope", "openid profile email")
                        .queryParam("state", "state-1")
                        .queryParam("code_challenge", codeChallenge())
                        .queryParam("code_challenge_method", "S256"))
                .andReturn().getResponse();
        return response.getRedirectedUrl() != null ? response.getRedirectedUrl() : "status:" + response.getStatus();
    }

    /** Submits the login form; returns where it redirects. */
    String signIn(String username, String password) throws Exception {
        return mvc.perform(post("/login")
                        .session(session)
                        .with(csrf())
                        .param("username", username)
                        .param("password", password))
                .andReturn().getResponse().getRedirectedUrl();
    }

    /** Follows a redirect back to the authorization endpoint; returns where it redirects. */
    String follow(String url) throws Exception {
        return mvc.perform(get(URI.create(url)).session(session).accept(MediaType.TEXT_HTML))
                .andReturn().getResponse().getRedirectedUrl();
    }

    /** Authorize, sign in, and return the authorization code. */
    String signInAndGetCode(String username, String password) throws Exception {
        String loginPage = authorize();
        if (!LOGIN_PAGE.equals(loginPage)) {
            throw new AssertionError("Expected the login page, got " + loginPage);
        }
        return code(follow(signIn(username, password)));
    }

    /** The authorization code of a redirect to the application, or null. */
    static String code(String redirect) {
        if (redirect == null || !redirect.startsWith(IntegrationFixtures.REDIRECT_URI)) {
            return null;
        }
        return UriComponentsBuilder.fromUriString(redirect).build().getQueryParams().getFirst("code");
    }

    String codeVerifier() {
        return codeVerifier;
    }

    private String codeChallenge() throws NoSuchAlgorithmException {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    }
}
