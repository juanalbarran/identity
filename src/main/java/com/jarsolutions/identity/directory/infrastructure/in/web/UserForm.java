package com.jarsolutions.identity.directory.infrastructure.in.web;

/** The new user page's fields, as typed. */
class UserForm {

    private String username;
    private String email;
    private String password;
    private String passwordConfirmation;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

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
    void clearPasswords() {
        password = null;
        passwordConfirmation = null;
    }
}
