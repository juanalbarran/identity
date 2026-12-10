package com.jarsolutions.identity.directory.application.port.in;

import com.jarsolutions.identity.directory.domain.application.Application;

/**
 * An application, and the secret just generated for it. The secret is only ever
 * available here: it is stored as a hash.
 *
 * @param clientSecret the new secret in plain text, or {@code null} if none was generated
 */
public record ApplicationWithSecret(Application application, String clientSecret) {

    @Override
    public String toString() {
        return "ApplicationWithSecret[application=" + application.id() + ", newSecret=" + (clientSecret != null) + "]";
    }
}
