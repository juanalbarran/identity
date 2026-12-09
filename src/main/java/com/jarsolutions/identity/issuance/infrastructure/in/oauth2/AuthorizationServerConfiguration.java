package com.jarsolutions.identity.issuance.infrastructure.in.oauth2;

import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.oauth2.server.authorization.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.security.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;

import com.jarsolutions.identity.authentication.application.port.in.UserSessionGuard;
import com.jarsolutions.identity.common.infrastructure.config.IdentityProperties;
import com.jarsolutions.identity.common.infrastructure.config.SecurityChainOrder;
import com.jarsolutions.identity.issuance.application.port.in.GetSigningKeysQuery;
import com.jarsolutions.identity.issuance.application.port.in.TokenSubjectQuery;
import com.jarsolutions.identity.issuance.application.port.out.LoadClientApplicationPort;

/**
 * Spring Authorization Server for the tenants' users: the protocol endpoints, the
 * registered clients, and the tokens. The login page the endpoints send browsers to
 * belongs to the authentication context.
 */
@Configuration(proxyBeanMethods = false)
class AuthorizationServerConfiguration {

    @Bean
    @Order(SecurityChainOrder.AUTHORIZATION_SERVER)
    SecurityFilterChain authorizationServerSecurityFilterChain(
            HttpSecurity http, AuthorizationServerSettings settings, UserSessionGuard sessionGuard,
            TokenSubjectQuery tokenSubjects) throws Exception {
        OAuth2AuthorizationServerConfigurer authorizationServer = new OAuth2AuthorizationServerConfigurer();
        http.securityMatcher(authorizationServer.getEndpointsMatcher())
                .with(authorizationServer, server -> server
                        .oidc(oidc -> oidc.userInfoEndpoint(userInfo ->
                                userInfo.userInfoMapper(new UserInfoMapper(tokenSubjects)))))
                .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
                // Browsers without a session go to the login page; other clients get 401
                .exceptionHandling(exceptions -> exceptions.defaultAuthenticationEntryPointFor(
                        new LoginUrlAuthenticationEntryPoint("/login"),
                        new MediaTypeRequestMatcher(MediaType.TEXT_HTML)))
                // Bearer tokens for the user info endpoint
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(withDefaults()))
                .addFilterAfter(new UserSessionGuardFilter(settings.getAuthorizationEndpoint(), sessionGuard),
                        SecurityContextHolderFilter.class);
        return http.build();
    }

    @Bean
    AuthorizationServerSettings authorizationServerSettings(IdentityProperties properties) {
        return AuthorizationServerSettings.builder().issuer(properties.issuer().toString()).build();
    }

    @Bean
    RegisteredClientRepository registeredClientRepository(
            LoadClientApplicationPort applications, IdentityProperties properties) {
        return new ApplicationRegisteredClientRepository(applications, properties);
    }

    @Bean
    OAuth2AuthorizationService authorizationService(JdbcOperations jdbc, RegisteredClientRepository clients) {
        return new JdbcOAuth2AuthorizationService(jdbc, clients);
    }

    @Bean
    OAuth2AuthorizationConsentService authorizationConsentService(
            JdbcOperations jdbc, RegisteredClientRepository clients) {
        return new JdbcOAuth2AuthorizationConsentService(jdbc, clients);
    }

    @Bean
    SigningKeyJwkSource jwkSource(GetSigningKeysQuery signingKeys) {
        return new SigningKeyJwkSource(signingKeys);
    }

    @Bean
    JwtDecoder jwtDecoder(SigningKeyJwkSource jwkSource) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    @Bean
    OAuth2TokenCustomizer<JwtEncodingContext> tokenClaimsCustomizer(
            TokenSubjectQuery tokenSubjects, SigningKeyJwkSource jwkSource, IdentityProperties properties) {
        return new TokenClaimsCustomizer(tokenSubjects, jwkSource, properties.tokens().idToken());
    }
}
