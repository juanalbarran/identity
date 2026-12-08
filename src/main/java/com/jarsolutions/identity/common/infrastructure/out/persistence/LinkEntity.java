package com.jarsolutions.identity.common.infrastructure.out.persistence;

import java.util.Objects;

import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;

import org.springframework.data.domain.Persistable;

/**
 * Base class for entities that map a link table: a composite id assigned by the caller,
 * never generated.
 *
 * <p>Spring Data decides between insert and update from {@link #isNew()}. With an
 * assigned id it would otherwise select the row first and then merge; this class marks
 * an entity as new until it is persisted or loaded, so a new link is a plain insert.
 *
 * @param <ID> the embedded id type
 */
@MappedSuperclass
public abstract class LinkEntity<ID> implements Persistable<ID> {

    @Transient
    private boolean newEntity = true;

    @Override
    public boolean isNew() {
        return newEntity;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        newEntity = false;
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        return Objects.equals(getId(), ((LinkEntity<?>) other).getId());
    }

    @Override
    public final int hashCode() {
        return getClass().hashCode();
    }
}
