package com.jarsolutions.identity.directory.application.port.in;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.jarsolutions.identity.directory.domain.application.ApplicationSettings;
import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;
import com.jarsolutions.identity.directory.domain.application.RedirectUriRule;

/**
 * The settings of a new or existing application, as an administrator enters them. The
 * name and the URIs are trimmed, and blank URIs dropped, on creation. The redirect URI
 * rules come from {@link RedirectUriRule}; {@link #redirectUriProblems()} and
 * {@link #postLogoutRedirectUriProblems()} say which URIs break them and why.
 */
public record ApplicationSettingsCommand(
        @NotBlank(message = "Enter a name.")
        @Size(max = 100, message = "Use at most 100 characters.")
        String name,

        @NotNull(message = "Choose a client type.")
        ClientType clientType,

        @NotNull(message = "Choose a protocol.")
        Protocol protocol,

        boolean ssoEnabled,

        @NotEmpty(message = "Enter at least one redirect URI.")
        Set<String> redirectUris,

        Set<String> postLogoutRedirectUris) {

    public static final String SSO_REQUIRES_OIDC = "Single Sign-On (SSO) requires OpenID Connect (OIDC).";
    public static final String REDIRECT_URI_RULE =
            "Use https, or http on 127.0.0.1, [::1] or localhost, without a fragment (#) or wildcard (*).";

    public ApplicationSettingsCommand {
        name = name == null ? null : name.strip();
        redirectUris = clean(redirectUris);
        postLogoutRedirectUris = clean(postLogoutRedirectUris);
    }

    @AssertTrue(message = SSO_REQUIRES_OIDC)
    public boolean isSsoAllowed() {
        return !ssoEnabled || protocol == null || ApplicationSettings.allowsSso(protocol);
    }

    @AssertTrue(message = REDIRECT_URI_RULE)
    public boolean isRedirectUrisValid() {
        return redirectUriProblems().isEmpty();
    }

    @AssertTrue(message = REDIRECT_URI_RULE)
    public boolean isPostLogoutRedirectUrisValid() {
        return postLogoutRedirectUriProblems().isEmpty();
    }

    /** One message per redirect URI that breaks the rules. */
    public List<String> redirectUriProblems() {
        return problems(redirectUris);
    }

    /** One message per post-logout redirect URI that breaks the rules. */
    public List<String> postLogoutRedirectUriProblems() {
        return problems(postLogoutRedirectUris);
    }

    public ApplicationSettings toSettings() {
        return new ApplicationSettings(name, clientType, protocol, ssoEnabled, redirectUris, postLogoutRedirectUris);
    }

    private static List<String> problems(Set<String> uris) {
        return uris.stream().map(RedirectUriRule::problem).flatMap(Optional::stream).toList();
    }

    /** Trimmed, without blanks, in the order entered. */
    private static Set<String> clean(Collection<String> uris) {
        if (uris == null) {
            return Set.of();
        }
        Set<String> cleaned = new LinkedHashSet<>();
        for (String uri : uris) {
            if (uri != null && !uri.isBlank()) {
                cleaned.add(uri.strip());
            }
        }
        return Collections.unmodifiableSet(cleaned);
    }
}
