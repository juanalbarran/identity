package com.jarsolutions.identity.authentication.infrastructure.in.web;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

import com.jarsolutions.identity.authentication.application.port.in.AuthenticateAdministratorUseCase;
import com.jarsolutions.identity.common.infrastructure.config.SecurityChainOrder;

/**
 * The admin console's sign-in. It shares the HTTP session with the user sign-in, but
 * keeps its security context and saved request under its own session attributes, so
 * neither sign-in grants or replaces the other.
 */
@Configuration(proxyBeanMethods = false)
class AdminSecurityConfiguration {

    static final String SAVED_REQUEST_ATTRIBUTE = "IDENTITY_ADMIN_SAVED_REQUEST";

    @Bean
    @Order(SecurityChainOrder.ADMIN_CONSOLE)
    SecurityFilterChain adminConsoleSecurityFilterChain(HttpSecurity http,
            AuthenticateAdministratorUseCase authenticateAdministrator, AdminSessions sessions) throws Exception {
        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
        requestCache.setSessionAttrName(SAVED_REQUEST_ATTRIBUTE);

        http.securityMatcher("/admin/**")
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/admin/login", "/admin/register").permitAll()
                        .anyRequest().hasAuthority(AdminAuthenticationProvider.ADMIN_AUTHORITY))
                .securityContext(context -> context.securityContextRepository(sessions.contextRepository()))
                .requestCache(cache -> cache.requestCache(requestCache))
                .formLogin(form -> form
                        .loginPage("/admin/login")
                        .defaultSuccessUrl("/admin", false)
                        .failureUrl("/admin/login?error"))
                // Only the admin sign-in ends: the session, and a user sign-in in it, stay
                .logout(logout -> logout
                        .logoutUrl("/admin/logout")
                        .logoutSuccessUrl("/admin/login?logout")
                        .invalidateHttpSession(false))
                .authenticationManager(new ProviderManager(
                        List.of(new AdminAuthenticationProvider(authenticateAdministrator))));
        return http.build();
    }
}
