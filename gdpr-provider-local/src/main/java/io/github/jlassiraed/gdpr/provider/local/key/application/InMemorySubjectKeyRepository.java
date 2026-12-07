package io.github.jlassiraed.gdpr.provider.local.key.application;

import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.RotatableKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps keys in memory, for development and tests. Keys and tombstones are lost on restart, and
 * with them the ability to read the protected data.
 */
public final class InMemorySubjectKeyRepository implements RotatableKeyRepository {

    // An empty value is the tombstone of an erased subject.
    private final Map<SubjectId, Optional<WrappedKey>> keys = new ConcurrentHashMap<>();

    @Override
    public Optional<WrappedKey> find(SubjectId subjectId) {
        Optional<WrappedKey> entry = keys.get(subjectId);
        if (entry == null) {
            return Optional.empty();
        }
        return Optional.of(entry.orElseThrow(SubjectErasedException::new));
    }

    @Override
    public WrappedKey saveIfAbsent(SubjectId subjectId, WrappedKey candidate) {
        return keys.computeIfAbsent(subjectId, id -> Optional.of(candidate))
                .orElseThrow(SubjectErasedException::new);
    }

    @Override
    public void destroy(SubjectId subjectId) {
        keys.put(subjectId, Optional.empty());
    }

    @Override
    public List<SubjectId> findSubjectsWithKey(Optional<SubjectId> after, int limit) {
        Comparator<SubjectId> order = Comparator.comparing(SubjectId::tenant).thenComparing(SubjectId::value);
        return keys.entrySet().stream()
                .filter(entry -> entry.getValue().isPresent())
                .map(Map.Entry::getKey)
                .filter(subject -> after.isEmpty() || order.compare(subject, after.get()) > 0)
                .sorted(order)
                .limit(limit)
                .toList();
    }

    @Override
    public boolean replace(SubjectId subjectId, WrappedKey expected, WrappedKey replacement) {
        return keys.replace(subjectId, Optional.of(expected), Optional.of(replacement));
    }
}
