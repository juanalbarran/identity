package com.jarsolutions.identity.directory.domain.application;

/** An application configuration that breaks one of the application rules. */
public class InvalidApplicationException extends RuntimeException {

    public InvalidApplicationException(String message) {
        super(message);
    }
}
