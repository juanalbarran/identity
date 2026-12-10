package com.jarsolutions.identity.directory.application.port.out;

import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ApplicationConflictException;

public interface SaveApplicationPort {

    /**
     * Stores a new application, with its redirect URIs. Service-to-service
     * authentication stays off.
     *
     * @return the application with its id
     * @throws ApplicationConflictException if the name is taken within the tenant or the
     *     client id is taken, including by an application created concurrently
     */
    Application create(Application application);

    /**
     * Stores the changes to an existing application: name, client type, secret,
     * protocol, Single Sign-On (SSO) and redirect URIs. The tenant and the client id
     * never change.
     *
     * @throws ApplicationConflictException if the new name is taken within the tenant
     */
    Application update(Application application);
}
