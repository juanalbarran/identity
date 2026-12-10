package com.jarsolutions.identity.directory.application.port.out;

import com.jarsolutions.identity.directory.domain.user.User;
import com.jarsolutions.identity.directory.domain.user.UserConflictException;

public interface SaveUserPort {

    /**
     * Stores a new user.
     *
     * @return the user with their id
     * @throws UserConflictException if the username or the email is taken within the
     *     tenant, including by a user created concurrently
     */
    User create(User user);

    /**
     * Stores the changes to an existing user: email and its verification, password and
     * whether the user is enabled. The tenant and the username never change.
     *
     * @throws UserConflictException if the new email is taken within the tenant
     */
    User update(User user);
}
