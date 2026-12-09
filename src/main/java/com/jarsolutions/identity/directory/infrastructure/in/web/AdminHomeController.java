package com.jarsolutions.identity.directory.infrastructure.in.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.jarsolutions.identity.authentication.application.port.in.AdminPrincipal;

/** The admin console's home page, for now empty. */
@Controller
class AdminHomeController {

    @GetMapping("/admin")
    String home(@AuthenticationPrincipal AdminPrincipal administrator, Model model) {
        model.addAttribute("administrator", administrator);
        return "admin/home";
    }
}
