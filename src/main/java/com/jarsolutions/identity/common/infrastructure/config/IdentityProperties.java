package com.jarsolutions.identity.common.infrastructure.config;

import java.net.URI;
import java.time.Duration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * The {@code identity.*} configuration, validated at startup.
 *
 * @param issuer the single issuer of all tenants, e.g. {@code http://localhost:8082}
 * @param signingKeyEncryptionKey 256 bits in Base64, the key that encrypts signing keys at rest
 * @param tokens the token lifetimes shared by every application
 * @param admin the admin console settings
 */
@Validated
@ConfigurationProperties("identity")
public record IdentityProperties(
        @NotNull URI issuer,
        @NotBlank String signingKeyEncryptionKey,
        @NotNull @Valid Tokens tokens,
        @NotNull @Valid Admin admin) {

    public record Tokens(
            @NotNull Duration authorizationCode,
            @NotNull Duration accessToken,
            @NotNull Duration idToken,
            @NotNull Duration refreshToken) {
    }

    /** @param registrationEnabled whether anyone may create a tenant at {@code /admin/register} */
    public record Admin(boolean registrationEnabled) {
    }
}
