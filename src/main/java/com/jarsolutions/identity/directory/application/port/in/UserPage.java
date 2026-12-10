package com.jarsolutions.identity.directory.application.port.in;

import java.util.List;

import com.jarsolutions.identity.directory.domain.user.User;

/**
 * One page of a tenant's users.
 *
 * @param page counted from 0
 * @param totalPages at least 1, even without users
 */
public record UserPage(List<User> users, int page, int totalPages, long totalUsers) {

    public UserPage {
        users = List.copyOf(users);
    }

    public boolean hasPrevious() {
        return page > 0;
    }

    public boolean hasNext() {
        return page + 1 < totalPages;
    }
}
