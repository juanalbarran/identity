package com.jarsolutions.identity.directory.infrastructure.in.web;

import java.util.Map;
import java.util.Set;

import jakarta.validation.ConstraintViolation;

import org.springframework.validation.BindingResult;

/** Reports a command's validation errors on the form fields they belong to. */
final class FormErrors {

    private FormErrors() {
    }

    /**
     * Rejects one form field per violation. The field is the last segment of the
     * violation's property path, renamed through {@code fields} when the command and the
     * form name it differently (such as {@code passwordLengthValid} for {@code password}).
     */
    static void reject(BindingResult errors, Set<? extends ConstraintViolation<?>> violations,
            Map<String, String> fields) {
        for (ConstraintViolation<?> violation : violations) {
            String path = violation.getPropertyPath().toString();
            String property = path.substring(path.lastIndexOf('.') + 1);
            errors.rejectValue(fields.getOrDefault(property, property), "invalid", violation.getMessage());
        }
    }
}
