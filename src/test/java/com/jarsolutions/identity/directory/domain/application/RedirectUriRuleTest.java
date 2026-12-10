package com.jarsolutions.identity.directory.domain.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RedirectUriRuleTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "https://app.example.com/callback",
            "https://app.example.com:8443/auth/callback?tenant=acme",
            "HTTPS://APP.EXAMPLE.COM/callback",
            "http://127.0.0.1:3000/callback",
            "http://localhost:8080/callback",
            "http://[::1]:3000/callback"})
    void httpsAndLoopbackHttpAreAccepted(String uri) {
        assertThat(RedirectUriRule.problem(uri)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://app.example.com/callback",
            "http://192.168.1.10/callback",
            "ftp://app.example.com/callback",
            "com.example.app:/callback",
            "/callback",
            "app.example.com/callback",
            "https://app.example.com/callback#section",
            "https://*.example.com/callback",
            "https://app.example.com/call back",
            " "})
    void everythingElseIsRefusedWithAReason(String uri) {
        assertThat(RedirectUriRule.problem(uri)).isPresent();
    }

    @Test
    void aUriLongerThanTheColumnIsRefused() {
        String uri = "https://app.example.com/" + "a".repeat(RedirectUriRule.MAX_LENGTH);

        assertThat(RedirectUriRule.problem(uri)).hasValueSatisfying(problem ->
                assertThat(problem).startsWith("Use at most 2048 characters").hasSizeLessThan(150));
    }
}
