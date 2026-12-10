package com.jarsolutions.identity.directory.infrastructure.in.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.jarsolutions.identity.authentication.application.port.in.AdminPrincipal;
import com.jarsolutions.identity.directory.application.port.in.ApplicationManagementQuery;
import com.jarsolutions.identity.directory.application.port.in.UserManagementQuery;

/** The admin console's overview: how many applications and users the tenant has. */
@Controller
class AdminHomeController {

    private final ApplicationManagementQuery applications;
    private final UserManagementQuery users;

    AdminHomeController(ApplicationManagementQuery applications, UserManagementQuery users) {
        this.applications = applications;
        this.users = users;
    }

    @GetMapping("/admin")
    String home(@AuthenticationPrincipal AdminPrincipal administrator, Model model) {
        model.addAttribute("applicationCount", applications.count(administrator.tenantId()));
        model.addAttribute("userCount", users.count(administrator.tenantId()));
        return "admin/home";
    }
}
