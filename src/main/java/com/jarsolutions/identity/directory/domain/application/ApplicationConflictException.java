package com.jarsolutions.identity.directory.domain.application;

/**
 * An application whose name is taken within its tenant, or whose client id is taken
 * across all tenants, or both.
 */
public class ApplicationConflictException extends RuntimeException {

    private final boolean nameTaken;
    private final boolean clientIdTaken;

    public ApplicationConflictException(boolean nameTaken, boolean clientIdTaken) {
        super("Application conflict: name taken=" + nameTaken + ", client id taken=" + clientIdTaken);
        this.nameTaken = nameTaken;
        this.clientIdTaken = clientIdTaken;
    }

    public boolean nameTaken() {
        return nameTaken;
    }

    public boolean clientIdTaken() {
        return clientIdTaken;
    }
}
