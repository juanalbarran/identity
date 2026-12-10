package com.jarsolutions.identity.directory.application.port.in;

import java.util.Locale;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A new tenant and its first administrator. Values are normalized on creation: the
 * tenant name is trimmed, the username and email are lowercased. The validation rules
 * apply to the normalized values.
 */
public record RegisterTenantCommand(
        @NotBlank(message = "Enter a tenant name.")
        @Size(min = 3, max = 100, message = "Use 3 to 100 characters.")
        String tenantName,

        @NotBlank(message = "Enter a username.")
        @Size(min = 3, max = 100, message = "Use 3 to 100 characters.")
        @Pattern(regexp = "[a-z0-9._-]*", message = "Use lowercase letters, digits, dots, hyphens, and underscores.")
        String username,

        @NotBlank(message = "Enter an email address.")
        @Email(message = "Enter a valid email address.")
        @Size(max = 255, message = "Use at most 255 characters.")
        String email,

        String password) {

    public RegisterTenantCommand {
        tenantName = tenantName == null ? null : tenantName.strip();
        username = username == null ? null : username.strip().toLowerCase(Locale.ROOT);
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    @AssertTrue(message = PasswordRule.MESSAGE)
    public boolean isPasswordLengthValid() {
        return PasswordRule.hasValidLength(password);
    }

    @Override
    public String toString() {
        return "RegisterTenantCommand[tenantName=" + tenantName + ", username=" + username + ", email=" + email + "]";
    }
}
