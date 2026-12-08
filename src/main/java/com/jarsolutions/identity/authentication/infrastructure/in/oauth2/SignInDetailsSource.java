package com.jarsolutions.identity.authentication.infrastructure.in.oauth2;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.security.authentication.AuthenticationDetailsSource;

class SignInDetailsSource implements AuthenticationDetailsSource<HttpServletRequest, SignInDetails> {

    @Override
    public SignInDetails buildDetails(HttpServletRequest request) {
        return new SignInDetails(SavedAuthorizationRequests.clientId(request, null).orElse(null));
    }
}
