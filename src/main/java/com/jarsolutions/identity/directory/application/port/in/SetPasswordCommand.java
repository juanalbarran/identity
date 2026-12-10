package com.jarsolutions.identity.directory.application.port.in;

import jakarta.validation.constraints.AssertTrue;

/** A new password for a user, chosen by an administrator. */
public record SetPasswordCommand(String password) {

    @AssertTrue(message = PasswordRule.MESSAGE)
    public boolean isPasswordLengthValid() {
        return PasswordRule.hasValidLength(password);
    }

    @Override
    public String toString() {
        return "SetPasswordCommand[password=***]";
    }
}
