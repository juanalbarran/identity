package com.jarsolutions.identity.directory.application.port.in;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;

/** The validation rules of the admin console's commands. */
class CommandValidationTest {

    private static final String PASSWORD = "a long enough password";

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void aValidNewApplicationHasNoViolations() {
        assertThat(validator.validate(new NewApplicationCommand("my-app.v2", settings(" App ", Protocol.OIDC, true,
                Set.of(" https://app.example.com/callback ", "", "  "))))).isEmpty();
    }

    @Test
    void theSettingsAreTrimmedAndBlankUrisDropped() {
        ApplicationSettingsCommand command = settings(" App ", Protocol.OIDC, false,
                Set.of(" https://app.example.com/callback ", " "));

        assertThat(command.name()).isEqualTo("App");
        assertThat(command.redirectUris()).containsExactly("https://app.example.com/callback");
    }

    @Test
    void eachApplicationRuleReportsOnItsProperty() {
        NewApplicationCommand command = new NewApplicationCommand("My App",
                new ApplicationSettingsCommand(" ", null, Protocol.OAUTH2, true,
                        Set.of("http://app.example.com/callback"), Set.of("https://app.example.com/#out")));

        assertThat(violations(command)).containsOnlyKeys(
                "clientId", "settings.name", "settings.clientType", "settings.ssoAllowed",
                "settings.redirectUrisValid", "settings.postLogoutRedirectUrisValid");
        assertThat(command.settings().redirectUriProblems()).singleElement().asString()
                .contains("http://app.example.com/callback");
    }

    @Test
    void anApplicationNeedsARedirectUri() {
        assertThat(violations(settings("App", Protocol.OIDC, false, Set.of()))).containsOnlyKeys("redirectUris");
    }

    @Test
    void newUsersAreNormalizedAndValidated() {
        NewUserCommand valid = new NewUserCommand(" Alice ", " ", PASSWORD);
        assertThat(valid.username()).isEqualTo("alice");
        assertThat(valid.email()).isNull();
        assertThat(validator.validate(valid)).isEmpty();

        assertThat(violations(new NewUserCommand("a b", "nope", "short")))
                .containsOnlyKeys("username", "email", "passwordLengthValid");
        assertThat(violations(new NewUserCommand("ab", null, "x".repeat(73)))).containsOnlyKeys(
                "username", "passwordLengthValid");
    }

    @Test
    void passwordsAndEmailsAreValidated() {
        assertThat(validator.validate(new SetPasswordCommand(PASSWORD))).isEmpty();
        assertThat(violations(new SetPasswordCommand(null))).containsOnlyKeys("passwordLengthValid");
        assertThat(new SetPasswordCommand(PASSWORD).toString()).doesNotContain(PASSWORD);
        assertThat(new NewUserCommand("alice", null, PASSWORD).toString()).doesNotContain(PASSWORD);

        assertThat(validator.validate(new ChangeEmailCommand(null))).isEmpty();
        assertThat(new ChangeEmailCommand(" Bob@Example.com ").email()).isEqualTo("bob@example.com");
        assertThat(violations(new ChangeEmailCommand("not an email"))).containsOnlyKeys("email");
    }

    private static ApplicationSettingsCommand settings(String name, Protocol protocol, boolean sso, Set<String> uris) {
        return new ApplicationSettingsCommand(name, ClientType.PUBLIC, protocol, sso, uris, Set.of());
    }

    private <T> Map<String, String> violations(T command) {
        return validator.validate(command).stream().collect(Collectors.toMap(
                violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage, (a, b) -> a));
    }
}
