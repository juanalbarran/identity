package com.jarsolutions.identity.authentication.infrastructure.in.web;

import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.web.WebAttributes;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.jarsolutions.identity.authentication.application.port.in.SignInSessionQuery;
import com.jarsolutions.identity.authentication.domain.SignInRejection;
import com.jarsolutions.identity.authentication.infrastructure.in.oauth2.SignInRejectedException;

/**
 * The user login page. It shows the application being signed in to, taken from the
 * saved authorization request; without one, it asks the user to start from an
 * application.
 */
@Controller
class LoginController {

    private final SignInSessionQuery sessions;
    private final HttpSessionRequestCache requestCache = new HttpSessionRequestCache();

    LoginController(SignInSessionQuery sessions) {
        this.sessions = sessions;
    }

    @GetMapping("/login")
    String login(HttpServletRequest request, HttpServletResponse response, Model model) {
        SavedRequest saved = requestCache.getRequest(request, response);
        String[] clientIds = saved == null ? null : saved.getParameterValues("client_id");
        Optional<String> applicationName = clientIds == null || clientIds.length != 1
                ? Optional.empty()
                : sessions.applicationName(clientIds[0]);
        model.addAttribute("applicationName", applicationName.orElse(null));
        model.addAttribute("error", errorMessage(request, applicationName.orElse("this application")));
        return "login";
    }

    private static String errorMessage(HttpServletRequest request, String applicationName) {
        if (request.getParameter("error") == null) {
            return null;
        }
        HttpSession session = request.getSession(false);
        Object exception = session == null ? null : session.getAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
        SignInRejection reason = exception instanceof SignInRejectedException rejected
                ? rejected.reason()
                : SignInRejection.BAD_CREDENTIALS;
        return switch (reason) {
            case UNKNOWN_CLIENT -> "Sign in from the application you want to use.";
            case BAD_CREDENTIALS -> "Invalid username or password.";
            case DISABLED -> "This account is disabled.";
            case NO_ACCESS -> "This account cannot sign in to " + applicationName + ".";
        };
    }
}
