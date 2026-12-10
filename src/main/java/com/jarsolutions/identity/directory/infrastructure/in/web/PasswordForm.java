package com.jarsolutions.identity.directory.infrastructure.in.web;

/** The set password page's fields, as typed. */
class PasswordForm {

    private String password;
    private String passwordConfirmation;

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPasswordConfirmation() {
        return passwordConfirmation;
    }

    public void setPasswordConfirmation(String passwordConfirmation) {
        this.passwordConfirmation = passwordConfirmation;
    }

    /** Clears the passwords, so a form shown again never echoes them. */
    void clear() {
        password = null;
        passwordConfirmation = null;
    }
}
