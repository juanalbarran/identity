package com.jarsolutions.identity.authentication.infrastructure.in.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.jarsolutions.identity.common.infrastructure.config.IdentityProperties;

/** The admin console's login page. */
@Controller
class AdminLoginController {

    private final boolean registrationEnabled;

    AdminLoginController(IdentityProperties properties) {
        this.registrationEnabled = properties.admin().registrationEnabled();
    }

    @GetMapping("/admin/login")
    String login(Model model) {
        model.addAttribute("registrationEnabled", registrationEnabled);
        return "admin/login";
    }
}
