package com.jarsolutions.identity.administrator.infrastructure.in.web;

import java.util.Objects;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;

import com.jarsolutions.identity.administrator.application.port.in.RegisterTenantCommand;
import com.jarsolutions.identity.administrator.application.port.in.RegisterTenantUseCase;
import com.jarsolutions.identity.administrator.domain.RegistrationConflictException;
import com.jarsolutions.identity.administrator.domain.SignedInAdministrator;
import com.jarsolutions.identity.common.infrastructure.config.IdentityProperties;

/**
 * The registration page: creates a tenant and its first administrator, then signs the
 * administrator in. Answers 404 Not Found unless registration is enabled.
 */
@Controller
class AdminRegistrationController {

    private final RegisterTenantUseCase registerTenant;
    private final AdminSessions sessions;
    private final Validator validator;
    private final boolean enabled;

    AdminRegistrationController(RegisterTenantUseCase registerTenant, AdminSessions sessions, Validator validator,
            IdentityProperties properties) {
        this.registerTenant = registerTenant;
        this.sessions = sessions;
        this.validator = validator;
        this.enabled = properties.admin().registrationEnabled();
    }

    @GetMapping("/admin/register")
    String form(@AuthenticationPrincipal AdminPrincipal administrator, @ModelAttribute("form") RegistrationForm form) {
        requireEnabled();
        return administrator != null ? "redirect:/admin" : "admin/register";
    }

    @PostMapping("/admin/register")
    String register(@AuthenticationPrincipal AdminPrincipal administrator,
            @ModelAttribute("form") RegistrationForm form, BindingResult errors,
            HttpServletRequest request, HttpServletResponse response) {
        requireEnabled();
        if (administrator != null) {
            return "redirect:/admin";
        }
        RegisterTenantCommand command = new RegisterTenantCommand(
                form.getTenantName(), form.getUsername(), form.getEmail(), form.getPassword());
        for (ConstraintViolation<RegisterTenantCommand> violation : validator.validate(command)) {
            String field = violation.getPropertyPath().toString();
            errors.rejectValue("passwordLengthValid".equals(field) ? "password" : field,
                    "invalid", violation.getMessage());
        }
        if (!Objects.equals(form.getPassword(), form.getPasswordConfirmation())) {
            errors.rejectValue("passwordConfirmation", "mismatch", "The passwords do not match.");
        }
        if (errors.hasErrors()) {
            form.clearPasswords();
            return "admin/register";
        }

        SignedInAdministrator registered;
        try {
            registered = registerTenant.register(command);
        } catch (RegistrationConflictException e) {
            if (e.tenantNameTaken()) {
                errors.rejectValue("tenantName", "taken", "This tenant name is already taken.");
            }
            if (e.usernameTaken()) {
                errors.rejectValue("username", "taken", "This username is already taken.");
            }
            form.clearPasswords();
            return "admin/register";
        }
        sessions.signIn(registered, request, response);
        return "redirect:/admin";
    }

    private void requireEnabled() {
        if (!enabled) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
