package io.github.jlassiraed.gdpr.core.subject.application;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.port.out.DataSubjectResolver;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The current data subject of a thread. Using it as a resolver states that every object handled
 * inside {@link #callAs} belongs to that subject. This is never the default, because the person
 * logged in does not necessarily own the data they handle.
 */
public final class SubjectContext implements DataSubjectResolver {

    private final ThreadLocal<SubjectId> current = new ThreadLocal<>();

    /** Runs the action with this subject, then restores the previous one. */
    public <T> T callAs(SubjectId subjectId, Supplier<T> action) {
        SubjectId previous = current.get();
        current.set(subjectId);
        try {
            return action.get();
        } finally {
            restore(previous);
        }
    }

    public Optional<SubjectId> current() {
        return Optional.ofNullable(current.get());
    }

    @Override
    public Optional<SubjectId> resolve(Object entity) {
        return current();
    }

    private void restore(SubjectId previous) {
        if (previous == null) {
            current.remove();
        } else {
            current.set(previous);
        }
    }
}
