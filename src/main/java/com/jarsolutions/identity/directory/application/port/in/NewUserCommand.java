package com.jarsolutions.identity.directory.application.port.in;

import java.util.Locale;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A new user of a tenant, with the initial password the administrator chose. The
 * username and email are trimmed and lowercased on creation, and a blank email means
 * none. The validation rules apply to the normalized values.
 */
public record NewUserCommand(
        @NotBlank(message = "Enter a username.")
        @Size(min = 3, max = 100, message = "Use 3 to 100 characters.")
        @Pattern(regexp = "[a-z0-9._-]*", message = "Use lowercase letters, digits, dots, hyphens, and underscores.")
        String username,

        @Email(message = "Enter a valid email address.")
        @Size(max = 255, message = "Use at most 255 characters.")
        String email,

        String password) {

    public NewUserCommand {
        username = username == null ? null : username.strip().toLowerCase(Locale.ROOT);
        email = ChangeEmailCommand.normalize(email);
    }

    @AssertTrue(message = PasswordRule.MESSAGE)
    public boolean isPasswordLengthValid() {
        return PasswordRule.hasValidLength(password);
    }

    @Override
    public String toString() {
        return "NewUserCommand[username=" + username + ", email=" + email + "]";
    }
}
