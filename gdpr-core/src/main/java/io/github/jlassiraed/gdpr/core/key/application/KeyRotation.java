package io.github.jlassiraed.gdpr.core.key.application;

import io.github.jlassiraed.gdpr.core.key.domain.KeyRing;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.key.port.out.RotatableKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Re-wraps every data key with the current key encryption key. The data keys themselves, and so the
 * encrypted data, do not change. Running it again after an interruption is safe.
 *
 * <p>For envelope encryption only: in delegated mode the stored keys are references, and the external
 * system rotates its own keys.
 */
public final class KeyRotation {

    private static final int PAGE_SIZE = 500;

    private final KeyManagementProvider keyProvider;
    private final RotatableKeyRepository keys;

    public KeyRotation(KeyManagementProvider keyProvider, RotatableKeyRepository keys) {
        this.keyProvider = Objects.requireNonNull(keyProvider);
        this.keys = Objects.requireNonNull(keys);
    }

    /** @return the number of keys re-wrapped */
    public long rewrapAll() {
        long rewrapped = 0;
        List<SubjectId> page = keys.findSubjectsWithKey(Optional.empty(), PAGE_SIZE);
        while (!page.isEmpty()) {
            rewrapped += page.stream()
                    .filter(this::rewrap)
                    .count();
            page = keys.findSubjectsWithKey(Optional.of(page.getLast()), PAGE_SIZE);
        }
        return rewrapped;
    }

    private boolean rewrap(SubjectId subjectId) {
        try {
            Optional<WrappedKey> current = keys.find(subjectId);
            return current.isPresent()
                    && keys.replace(subjectId, current.get(), rewrapped(current.get()));
        } catch (SubjectErasedException erasedMeanwhile) {
            return false;
        }
    }

    private WrappedKey rewrapped(WrappedKey stored) {
        return KeyRing.read(stored).map(keyProvider::rewrap).stored();
    }
}
