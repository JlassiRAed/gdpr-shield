package io.github.jlassiraed.gdpr.core.key.port.out;

import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import java.util.Optional;

/** A repository whose stored keys can be listed and replaced, as rotating the key encryption key needs. */
public interface RotatableKeyRepository extends SubjectKeyRepository {

    /**
     * Subjects that have a key, ordered by tenant then identifier.
     *
     * @param after the last subject of the previous page, or empty for the first page
     */
    List<SubjectId> findSubjectsWithKey(Optional<SubjectId> after, int limit);

    /**
     * Replaces the key only if it is still the expected one, so that an erasure running at the same
     * time always wins.
     *
     * @return whether the key was replaced
     */
    boolean replace(SubjectId subjectId, WrappedKey expected, WrappedKey replacement);
}
