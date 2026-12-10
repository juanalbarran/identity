package com.jarsolutions.identity.directory.application.port.in;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A new application. The client id is trimmed but not lowercased: clients send it as
 * it is, so it must already be in lowercase.
 */
public record NewApplicationCommand(
        @NotBlank(message = "Enter a client id.")
        @Size(min = 3, max = 100, message = "Use 3 to 100 characters.")
        @Pattern(regexp = "[a-z0-9._-]*", message = "Use lowercase letters, digits, dots, hyphens, and underscores.")
        String clientId,

        @NotNull
        @Valid
        ApplicationSettingsCommand settings) {

    public NewApplicationCommand {
        clientId = clientId == null ? null : clientId.strip();
    }
}
