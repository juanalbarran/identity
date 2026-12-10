package com.jarsolutions.identity.directory.infrastructure.in.web;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.Validator;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jarsolutions.identity.authentication.application.port.in.AdminPrincipal;
import com.jarsolutions.identity.directory.application.port.in.ApplicationManagementQuery;
import com.jarsolutions.identity.directory.application.port.in.ChangeEmailCommand;
import com.jarsolutions.identity.directory.application.port.in.ManageAccessUseCase;
import com.jarsolutions.identity.directory.application.port.in.ManageUsersUseCase;
import com.jarsolutions.identity.directory.application.port.in.NewUserCommand;
import com.jarsolutions.identity.directory.application.port.in.NotFoundInTenantException;
import com.jarsolutions.identity.directory.application.port.in.SetPasswordCommand;
import com.jarsolutions.identity.directory.application.port.in.UserManagementQuery;
import com.jarsolutions.identity.directory.domain.user.User;
import com.jarsolutions.identity.directory.domain.user.UserConflictException;

/**
 * The admin console's user pages: list, create, show with access grants, edit the
 * email, enable or disable, and set the password.
 */
@Controller
@RequestMapping("/admin/users")
class UsersController {

    private static final Map<String, String> FIELDS = Map.of("passwordLengthValid", "password");

    private final UserManagementQuery users;
    private final ManageUsersUseCase manage;
    private final ManageAccessUseCase access;
    private final ApplicationManagementQuery applications;
    private final Validator validator;

    UsersController(UserManagementQuery users, ManageUsersUseCase manage, ManageAccessUseCase access,
            ApplicationManagementQuery applications, Validator validator) {
        this.users = users;
        this.manage = manage;
        this.access = access;
        this.applications = applications;
        this.validator = validator;
    }

    /** {@code page} counts from 1 in the address, and from 0 in the query. */
    @GetMapping
    String list(@AuthenticationPrincipal AdminPrincipal administrator,
            @RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("users", users.page(administrator.tenantId(), page - 1));
        return "admin/users/list";
    }

    @GetMapping("/new")
    String newForm(@ModelAttribute("form") UserForm form) {
        return "admin/users/new";
    }

    @PostMapping("/new")
    String create(@AuthenticationPrincipal AdminPrincipal administrator, @ModelAttribute("form") UserForm form,
            BindingResult errors, RedirectAttributes redirect) {
        NewUserCommand command = new NewUserCommand(form.getUsername(), form.getEmail(), form.getPassword());
        FormErrors.reject(errors, validator.validate(command), FIELDS);
        confirm(form.getPassword(), form.getPasswordConfirmation(), errors);
        if (errors.hasErrors()) {
            form.clearPasswords();
            return "admin/users/new";
        }
        User user;
        try {
            user = manage.create(administrator.tenantId(), command);
        } catch (UserConflictException e) {
            if (e.usernameTaken()) {
                errors.rejectValue("username", "taken", "Another user of this tenant has this username.");
            }
            if (e.emailTaken()) {
                errors.rejectValue("email", "taken", "Another user of this tenant has this email.");
            }
            form.clearPasswords();
            return "admin/users/new";
        }
        redirect.addFlashAttribute("message", "User created. Grant them access to an application below.");
        return "redirect:/admin/users/" + user.id();
    }

    @GetMapping("/{id}")
    String show(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id, Model model) {
        model.addAttribute("user", require(administrator, id));
        Set<UUID> granted = users.grantedApplicationIds(administrator.tenantId(), id);
        model.addAttribute("applications", applications.list(administrator.tenantId()));
        model.addAttribute("granted", granted);
        return "admin/users/show";
    }

    @GetMapping("/{id}/edit")
    String editForm(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id, Model model) {
        User user = require(administrator, id);
        EmailForm form = new EmailForm();
        form.setEmail(user.email());
        model.addAttribute("user", user);
        model.addAttribute("form", form);
        return "admin/users/edit";
    }

    @PostMapping("/{id}/edit")
    String update(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id,
            @ModelAttribute("form") EmailForm form, BindingResult errors, Model model, RedirectAttributes redirect) {
        model.addAttribute("user", require(administrator, id));
        ChangeEmailCommand command = new ChangeEmailCommand(form.getEmail());
        FormErrors.reject(errors, validator.validate(command), Map.of());
        if (errors.hasErrors()) {
            return "admin/users/edit";
        }
        try {
            manage.changeEmail(administrator.tenantId(), id, command);
        } catch (UserConflictException e) {
            errors.rejectValue("email", "taken", "Another user of this tenant has this email.");
            return "admin/users/edit";
        }
        redirect.addFlashAttribute("message", "User saved.");
        return "redirect:/admin/users/" + id;
    }

    @PostMapping("/{id}/enabled")
    String setEnabled(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id,
            @RequestParam boolean enabled, RedirectAttributes redirect) {
        manage.setEnabled(administrator.tenantId(), id, enabled);
        redirect.addFlashAttribute("message", enabled ? "User enabled." : "User disabled. They can no longer sign in.");
        return "redirect:/admin/users/" + id;
    }

    @GetMapping("/{id}/password")
    String passwordForm(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id,
            @ModelAttribute("form") PasswordForm form, Model model) {
        model.addAttribute("user", require(administrator, id));
        return "admin/users/password";
    }

    @PostMapping("/{id}/password")
    String setPassword(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id,
            @ModelAttribute("form") PasswordForm form, BindingResult errors, Model model, RedirectAttributes redirect) {
        model.addAttribute("user", require(administrator, id));
        SetPasswordCommand command = new SetPasswordCommand(form.getPassword());
        FormErrors.reject(errors, validator.validate(command), FIELDS);
        confirm(form.getPassword(), form.getPasswordConfirmation(), errors);
        if (errors.hasErrors()) {
            form.clear();
            return "admin/users/password";
        }
        manage.setPassword(administrator.tenantId(), id, command);
        redirect.addFlashAttribute("message", "Password changed.");
        return "redirect:/admin/users/" + id;
    }

    /** {@code granted} is the access the user should have afterwards. */
    @PostMapping("/{id}/access/{applicationId}")
    String setAccess(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id,
            @PathVariable UUID applicationId, @RequestParam boolean granted, RedirectAttributes redirect) {
        if (granted) {
            access.grant(administrator.tenantId(), id, applicationId);
            redirect.addFlashAttribute("message", "Access granted.");
        } else {
            access.revoke(administrator.tenantId(), id, applicationId);
            redirect.addFlashAttribute("message", "Access revoked.");
        }
        return "redirect:/admin/users/" + id;
    }

    private User require(AdminPrincipal administrator, UUID id) {
        return users.find(administrator.tenantId(), id).orElseThrow(() -> new NotFoundInTenantException("user", id));
    }

    private static void confirm(String password, String confirmation, BindingResult errors) {
        if (!Objects.equals(password, confirmation)) {
            errors.rejectValue("passwordConfirmation", "mismatch", "The passwords do not match.");
        }
    }
}
