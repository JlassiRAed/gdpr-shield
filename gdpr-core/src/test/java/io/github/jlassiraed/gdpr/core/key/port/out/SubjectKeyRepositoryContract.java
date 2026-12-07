package io.github.jlassiraed.gdpr.core.key.port.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What every {@link SubjectKeyRepository} must do: each implementation extends this test. */
public abstract class SubjectKeyRepositoryContract {

    private final SubjectId jane = SubjectId.of("1");
    private final WrappedKey key = new WrappedKey(new byte[] {1});
    private SubjectKeyRepository repository;

    /** Returns an empty repository, isolated from the ones of the other tests. */
    protected abstract SubjectKeyRepository newRepository();

    @BeforeEach
    void createRepository() {
        repository = newRepository();
    }

    @Test
    void findsNothingForAnUnknownSubject() {
        assertThat(repository.find(jane)).isEmpty();
    }

    @Test
    void keepsTheFirstKey() {
        repository.saveIfAbsent(jane, key);

        assertThat(repository.saveIfAbsent(jane, new WrappedKey(new byte[] {2}))).isEqualTo(key);
        assertThat(repository.find(jane)).contains(key);
    }

    @Test
    void isolatesTenants() {
        repository.saveIfAbsent(jane, key);

        assertThat(repository.find(jane.inTenant("acme"))).isEmpty();
    }

    @Test
    void neverRecreatesAKeyAfterDestruction() {
        repository.destroy(jane);
        repository.destroy(jane);

        assertThatThrownBy(() -> repository.find(jane)).isInstanceOf(SubjectErasedException.class);
        assertThatThrownBy(() -> repository.saveIfAbsent(jane, key))
                .isInstanceOf(SubjectErasedException.class);
    }

    @Test
    void forgetsTheKeyOfADestroyedSubject() {
        repository.saveIfAbsent(jane, key);

        repository.destroy(jane);

        assertThatThrownBy(() -> repository.find(jane)).isInstanceOf(SubjectErasedException.class);
    }

    @Test
    void givesEveryConcurrentCallerTheSameKey() throws Exception {
        var calls = IntStream.range(1, 20).mapToObj(this::saving).toList();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var results = executor.invokeAll(calls);

            var winner = repository.find(jane).orElseThrow();
            for (Future<WrappedKey> result : results) {
                assertThat(result.get()).isEqualTo(winner);
            }
        }
    }

    @Test
    void listsAndReplacesKeys() {
        assumeTrue(repository instanceof RotatableKeyRepository, "rotation is optional");
        RotatableKeyRepository rotatable = (RotatableKeyRepository) repository;
        SubjectId john = SubjectId.of("2");
        WrappedKey rotated = new WrappedKey(new byte[] {9});
        rotatable.saveIfAbsent(john, key);
        rotatable.saveIfAbsent(jane, key);
        rotatable.destroy(SubjectId.of("3"));

        assertThat(rotatable.findSubjectsWithKey(Optional.empty(), 1)).containsExactly(jane);
        assertThat(rotatable.findSubjectsWithKey(Optional.of(jane), 5)).containsExactly(john);
        assertThat(rotatable.replace(jane, rotated, rotated)).isFalse();
        assertThat(rotatable.replace(jane, key, rotated)).isTrue();
        assertThat(rotatable.find(jane)).contains(rotated);
    }

    @Test
    void erasureWinsOverConcurrentCreation() {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            // Each creation either happens before the erasure or is refused.
            IntStream.range(1, 20).forEach(content -> executor.submit(saving(content)));
            repository.destroy(jane);
        }

        assertThatThrownBy(() -> repository.find(jane)).isInstanceOf(SubjectErasedException.class);
    }

    private Callable<WrappedKey> saving(int content) {
        WrappedKey candidate = new WrappedKey(new byte[] {(byte) content});
        return () -> repository.saveIfAbsent(jane, candidate);
    }
}
