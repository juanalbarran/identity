package com.jarsolutions.identity.directory.application.port.in;

import java.util.Locale;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** A user's new email; trimmed and lowercased, and a blank email means none. */
public record ChangeEmailCommand(
        @Email(message = "Enter a valid email address.")
        @Size(max = 255, message = "Use at most 255 characters.")
        String email) {

    public ChangeEmailCommand {
        email = normalize(email);
    }

    static String normalize(String email) {
        return email == null || email.isBlank() ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
