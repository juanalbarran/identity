package com.jarsolutions.identity.directory.infrastructure.in.web;

import java.util.Map;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jarsolutions.identity.authentication.application.port.in.AdminPrincipal;
import com.jarsolutions.identity.directory.application.port.in.ApplicationManagementQuery;
import com.jarsolutions.identity.directory.application.port.in.ApplicationSettingsCommand;
import com.jarsolutions.identity.directory.application.port.in.ApplicationWithSecret;
import com.jarsolutions.identity.directory.application.port.in.ManageApplicationsUseCase;
import com.jarsolutions.identity.directory.application.port.in.NewApplicationCommand;
import com.jarsolutions.identity.directory.application.port.in.NotFoundInTenantException;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ApplicationConflictException;

/**
 * The admin console's application pages: list, register, show, edit, and regenerate the
 * secret. A newly generated secret is passed to the next page as a flash attribute and
 * shown once.
 */
@Controller
@RequestMapping("/admin/applications")
class ApplicationsController {

    /** Command properties that the form names differently. */
    private static final Map<String, String> FIELDS = Map.of(
            "ssoAllowed", "ssoEnabled",
            "redirectUrisValid", "redirectUris",
            "postLogoutRedirectUrisValid", "postLogoutRedirectUris");

    private final ApplicationManagementQuery applications;
    private final ManageApplicationsUseCase manage;
    private final Validator validator;

    ApplicationsController(ApplicationManagementQuery applications, ManageApplicationsUseCase manage,
            Validator validator) {
        this.applications = applications;
        this.manage = manage;
        this.validator = validator;
    }

    @GetMapping
    String list(@AuthenticationPrincipal AdminPrincipal administrator, Model model) {
        model.addAttribute("applications", applications.list(administrator.tenantId()));
        return "admin/applications/list";
    }

    @GetMapping("/new")
    String newForm(@ModelAttribute("form") ApplicationForm form) {
        return "admin/applications/new";
    }

    @PostMapping("/new")
    String create(@AuthenticationPrincipal AdminPrincipal administrator,
            @ModelAttribute("form") ApplicationForm form, BindingResult errors, RedirectAttributes redirect) {
        NewApplicationCommand command = form.toNewCommand();
        FormErrors.reject(errors, validator.validate(command), FIELDS);
        if (errors.hasErrors()) {
            explainRedirectUris(command.settings(), errors);
            return "admin/applications/new";
        }
        ApplicationWithSecret created;
        try {
            created = manage.create(administrator.tenantId(), command);
        } catch (ApplicationConflictException e) {
            if (e.nameTaken()) {
                errors.rejectValue("name", "taken", "Another application of this tenant has this name.");
            }
            if (e.clientIdTaken()) {
                errors.rejectValue("clientId", "taken", "This client id is already taken.");
            }
            return "admin/applications/new";
        }
        return done(created, "Application registered.", redirect);
    }

    @GetMapping("/{id}")
    String show(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id, Model model) {
        Application application = require(administrator, id);
        model.addAttribute("app", application);
        model.addAttribute("redirectUris", application.redirectUris().stream().sorted().toList());
        model.addAttribute("postLogoutRedirectUris", application.postLogoutRedirectUris().stream().sorted().toList());
        return "admin/applications/show";
    }

    @GetMapping("/{id}/edit")
    String editForm(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id, Model model) {
        Application application = require(administrator, id);
        model.addAttribute("app", application);
        model.addAttribute("form", ApplicationForm.of(application));
        return "admin/applications/edit";
    }

    @PostMapping("/{id}/edit")
    String update(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id,
            @ModelAttribute("form") ApplicationForm form, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        Application application = require(administrator, id);
        model.addAttribute("app", application);
        ApplicationSettingsCommand command = form.toSettingsCommand();
        FormErrors.reject(errors, validator.validate(command), FIELDS);
        if (errors.hasErrors()) {
            explainRedirectUris(command, errors);
            return "admin/applications/edit";
        }
        ApplicationWithSecret updated;
        try {
            updated = manage.update(administrator.tenantId(), id, command);
        } catch (ApplicationConflictException e) {
            errors.rejectValue("name", "taken", "Another application of this tenant has this name.");
            return "admin/applications/edit";
        }
        return done(updated, "Application saved.", redirect);
    }

    @PostMapping("/{id}/secret")
    String regenerateSecret(@AuthenticationPrincipal AdminPrincipal administrator, @PathVariable UUID id,
            RedirectAttributes redirect) {
        Application application = require(administrator, id);
        if (application.isPublicClient()) {
            redirect.addFlashAttribute("message", "A public client has no secret.");
            return "redirect:/admin/applications/" + id;
        }
        return done(manage.regenerateSecret(administrator.tenantId(), id),
                "New secret generated. The old secret no longer works.", redirect);
    }

    private Application require(AdminPrincipal administrator, UUID id) {
        return applications.find(administrator.tenantId(), id)
                .orElseThrow(() -> new NotFoundInTenantException("application", id));
    }

    /** Lists each URI that breaks the rules, under the generic rule the validation reported. */
    private static void explainRedirectUris(ApplicationSettingsCommand command, BindingResult errors) {
        command.redirectUriProblems().forEach(problem -> errors.rejectValue("redirectUris", "invalid", problem));
        command.postLogoutRedirectUriProblems()
                .forEach(problem -> errors.rejectValue("postLogoutRedirectUris", "invalid", problem));
    }

    private static String done(ApplicationWithSecret result, String message, RedirectAttributes redirect) {
        redirect.addFlashAttribute("message", message);
        if (result.clientSecret() != null) {
            redirect.addFlashAttribute("clientSecret", result.clientSecret());
        }
        return "redirect:/admin/applications/" + result.application().id();
    }
}
