package com.jarsolutions.identity.authentication.infrastructure.in.web;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

import com.jarsolutions.identity.authentication.application.port.in.AuthenticateUserUseCase;
import com.jarsolutions.identity.common.infrastructure.config.SecurityChainOrder;

/**
 * The login page of the tenants' users, where the authorization endpoint sends a
 * browser without a session. Also the chain of every request no other chain matches.
 */
@Configuration(proxyBeanMethods = false)
class UserSignInSecurityConfiguration {

    @Bean
    @Order(SecurityChainOrder.USER_SIGN_IN)
    SecurityFilterChain userSignInSecurityFilterChain(HttpSecurity http, AuthenticateUserUseCase authenticateUser)
            throws Exception {
        http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/login", "/error", "/webjars/**", "/css/**", "/favicon.ico").permitAll()
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .authenticationDetailsSource(new SignInDetailsSource())
                        .failureUrl("/login?error"))
                .authenticationManager(new ProviderManager(List.of(new UserAuthenticationProvider(authenticateUser))));
        return http.build();
    }
}
