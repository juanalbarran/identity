package com.jarsolutions.identity.directory.infrastructure.in.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

import com.jarsolutions.identity.authentication.application.port.in.AdminPrincipal;
import com.jarsolutions.identity.directory.application.port.in.NotFoundInTenantException;

/**
 * Shared by the admin console's management pages: the signed-in administrator for the
 * navigation bar, and 404 Not Found for an id that is malformed, unknown or of another
 * tenant, so the three cannot be told apart.
 */
@ControllerAdvice(assignableTypes = {
        AdminHomeController.class, ApplicationsController.class, UsersController.class})
class AdminConsoleAdvice {

    @ModelAttribute("administrator")
    AdminPrincipal administrator(@AuthenticationPrincipal AdminPrincipal administrator) {
        return administrator;
    }

    @ExceptionHandler({NotFoundInTenantException.class, MethodArgumentTypeMismatchException.class})
    ModelAndView notFound() {
        return new ModelAndView("error", Map.of("status", 404), HttpStatus.NOT_FOUND);
    }
}
