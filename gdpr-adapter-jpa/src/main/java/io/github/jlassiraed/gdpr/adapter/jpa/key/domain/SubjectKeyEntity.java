package io.github.jlassiraed.gdpr.adapter.jpa.key.domain;

import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Optional;

/**
 * One row per subject: its wrapped key, or the tombstone left when the subject was erased. Public
 * only so that a persistence unit can register it; it is not meant to be used directly.
 */
@Entity
@Table(name = "gdpr_subject_key")
public class SubjectKeyEntity {

    @Embeddable
    public record Id(
            @Column(name = "tenant", length = 128) String tenant,
            @Column(name = "subject_id", length = 128) String subjectId) {

        public static Id of(SubjectId subject) {
            return new Id(subject.tenant(), subject.value());
        }
    }

    @EmbeddedId
    private Id id;

    // Null once the subject is erased.
    @Column(name = "wrapped_key", length = 2048)
    private byte[] wrappedKey;

    @Column(name = "erased", nullable = false)
    private boolean erased;

    protected SubjectKeyEntity() {
    }

    private SubjectKeyEntity(Id id, byte[] wrappedKey, boolean erased) {
        this.id = id;
        this.wrappedKey = wrappedKey;
        this.erased = erased;
    }

    public static SubjectKeyEntity withKey(SubjectId subject, WrappedKey key) {
        return new SubjectKeyEntity(Id.of(subject), key.bytes(), false);
    }

    public static SubjectKeyEntity tombstone(SubjectId subject) {
        return new SubjectKeyEntity(Id.of(subject), null, true);
    }

    public SubjectId subject() {
        return new SubjectId(id.tenant(), id.subjectId());
    }

    public boolean isErased() {
        return erased;
    }

    public Optional<WrappedKey> key() {
        return Optional.ofNullable(wrappedKey).map(WrappedKey::new);
    }

    public void erase() {
        wrappedKey = null;
        erased = true;
    }
}
