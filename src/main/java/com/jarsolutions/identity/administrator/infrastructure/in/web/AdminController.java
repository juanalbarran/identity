package com.jarsolutions.identity.administrator.infrastructure.in.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.jarsolutions.identity.common.infrastructure.config.IdentityProperties;

/** The admin console's login page and, for now, an empty home page. */
@Controller
class AdminController {

    private final boolean registrationEnabled;

    AdminController(IdentityProperties properties) {
        this.registrationEnabled = properties.admin().registrationEnabled();
    }

    @GetMapping("/admin/login")
    String login(Model model) {
        model.addAttribute("registrationEnabled", registrationEnabled);
        return "admin/login";
    }

    @GetMapping("/admin")
    String home(@AuthenticationPrincipal AdminPrincipal administrator, Model model) {
        model.addAttribute("administrator", administrator);
        return "admin/home";
    }
}
