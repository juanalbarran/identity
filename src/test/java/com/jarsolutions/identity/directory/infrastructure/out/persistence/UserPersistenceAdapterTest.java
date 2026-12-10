package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceFixtures;
import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.directory.domain.user.User;
import com.jarsolutions.identity.directory.domain.user.UserConflictException;

@PersistenceTest
@Import(UserPersistenceAdapter.class)
class UserPersistenceAdapterTest {

    @Autowired
    private UserPersistenceAdapter adapter;

    @Autowired
    private PersistenceFixtures fixtures;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void createsAndUpdatesAUser() {
        UUID tenantId = fixtures.tenant().getId();
        User created = adapter.create(User.create(tenantId, "alice", "alice@example.com", "{bcrypt}hash"));

        User changed = created.withEmail("alice@other.example").withPasswordHash("{bcrypt}new").withEnabled(false);
        adapter.update(changed);
        entityManager.flush();
        entityManager.clear();

        assertThat(created.id()).isNotNull();
        assertThat(adapter.findById(created.id())).contains(changed);
        assertThat(adapter.findByTenantIdAndEmail(tenantId, "alice@other.example")).contains(changed);
    }

    @Test
    void pagesTheTenantsUsersByUsername() {
        UUID tenantId = fixtures.tenant().getId();
        for (String username : new String[] {"carol", "alice", "bob"}) {
            adapter.create(User.create(tenantId, username, null, "{bcrypt}hash"));
        }
        adapter.create(User.create(fixtures.tenant().getId(), "aaron", null, "{bcrypt}hash"));

        assertThat(adapter.findPageByTenantId(tenantId, 0, 2)).extracting(User::username).containsExactly("alice", "bob");
        assertThat(adapter.findPageByTenantId(tenantId, 1, 2)).extracting(User::username).containsExactly("carol");
        assertThat(adapter.countByTenantId(tenantId)).isEqualTo(3);
    }

    @Test
    void aTakenUsernameViolatingTheConstraintBecomesTheDomainException() {
        UUID tenantId = fixtures.tenant().getId();
        adapter.create(User.create(tenantId, "alice", null, "{bcrypt}hash"));

        assertThatThrownBy(() -> adapter.create(User.create(tenantId, "alice", null, "{bcrypt}hash")))
                .isInstanceOfSatisfying(UserConflictException.class, e -> {
                    assertThat(e.usernameTaken()).isTrue();
                    assertThat(e.emailTaken()).isFalse();
                });
    }

    @Test
    void aTakenEmailOnUpdateBecomesTheDomainException() {
        UUID tenantId = fixtures.tenant().getId();
        adapter.create(User.create(tenantId, "alice", "taken@example.com", "{bcrypt}hash"));
        User bob = adapter.create(User.create(tenantId, "bob", null, "{bcrypt}hash"));

        assertThatThrownBy(() -> adapter.update(bob.withEmail("taken@example.com")))
                .isInstanceOfSatisfying(UserConflictException.class, e -> assertThat(e.emailTaken()).isTrue());
    }
}
