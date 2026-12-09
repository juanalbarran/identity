package com.jarsolutions.identity.issuance.infrastructure.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.EnumSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import com.jarsolutions.identity.common.infrastructure.out.persistence.PersistenceTest;
import com.jarsolutions.identity.issuance.domain.signingkey.SigningKeyStatus;

@PersistenceTest
class SigningKeyJpaRepositoryTest {

    @Autowired
    private SigningKeyJpaRepository keys;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void findsActiveKey() {
        SigningKeyEntity key = keys.saveAndFlush(key("k1"));
        entityManager.clear();

        SigningKeyEntity active = keys.findActive().orElseThrow();

        assertThat(active).isEqualTo(key);
        assertThat(active.getStatus()).isEqualTo(SigningKeyStatus.ACTIVE);
        assertThat(active.getRetiredAt()).isNull();
        assertThat(active.getPublicKey()).isEqualTo("public-k1");
    }

    @Test
    void rejectsSecondActiveKey() {
        keys.saveAndFlush(key("k1"));

        assertThatThrownBy(() -> keys.saveAndFlush(key("k2")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rotatesKeyInOneTransaction() {
        SigningKeyEntity old = keys.saveAndFlush(key("k1"));

        old.retire(Instant.now());
        keys.saveAndFlush(old);
        keys.saveAndFlush(key("k2"));
        entityManager.clear();

        assertThat(keys.findActive()).map(SigningKeyEntity::getKid).contains("k2");
        assertThat(keys.findAllByStatusIn(EnumSet.allOf(SigningKeyStatus.class)))
                .extracting(SigningKeyEntity::getKid, SigningKeyEntity::getStatus)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("k1", SigningKeyStatus.RETIRED),
                        org.assertj.core.groups.Tuple.tuple("k2", SigningKeyStatus.ACTIVE));
    }

    @Test
    void rejectsDuplicateKid() {
        SigningKeyEntity first = keys.saveAndFlush(key("k1"));
        first.retire(Instant.now());
        keys.saveAndFlush(first);

        assertThatThrownBy(() -> keys.saveAndFlush(key("k1")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static SigningKeyEntity key(String kid) {
        return new SigningKeyEntity(kid, "RS256", "public-" + kid, "encrypted-" + kid);
    }
}
