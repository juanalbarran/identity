package com.jarsolutions.identity.directory.domain.application;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Which addresses an application may be redirected to after sign-in or sign-out. The
 * authorization server compares redirect URIs exactly, so a URI must be complete: it
 * is absolute, has no fragment and no wildcard, and uses {@code https}. Plain
 * {@code http} is accepted only on a loopback address, for development.
 */
public final class RedirectUriRule {

    public static final int MAX_LENGTH = 2048;

    private static final Set<String> LOOPBACK_HOSTS = Set.of("127.0.0.1", "[::1]", "localhost");

    private RedirectUriRule() {
    }

    /** Why the URI is refused, or empty if it is accepted. */
    public static Optional<String> problem(String value) {
        if (value == null || value.isBlank()) {
            return Optional.of("A redirect URI is empty.");
        }
        if (value.length() > MAX_LENGTH) {
            return Optional.of("Use at most " + MAX_LENGTH + " characters: " + abbreviate(value));
        }
        if (value.contains("*")) {
            return Optional.of("Wildcards are not allowed: " + value);
        }
        URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException e) {
            return Optional.of("Not a valid URI: " + value);
        }
        if (!uri.isAbsolute() || uri.getHost() == null) {
            return Optional.of("Use a complete address, such as https://app.example.com/callback: " + value);
        }
        if (uri.getRawFragment() != null) {
            return Optional.of("A redirect URI cannot have a fragment (#): " + value);
        }
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (scheme.equals("https") || (scheme.equals("http") && LOOPBACK_HOSTS.contains(host))) {
            return Optional.empty();
        }
        return Optional.of("Use https, or http on 127.0.0.1, [::1] or localhost: " + value);
    }

    private static String abbreviate(String value) {
        return value.substring(0, 60) + "...";
    }
}
