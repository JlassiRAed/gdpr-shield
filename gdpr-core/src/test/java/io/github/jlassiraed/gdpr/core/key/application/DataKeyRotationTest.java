package io.github.jlassiraed.gdpr.core.key.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.KeyRing;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.CipherEngine;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.key.port.out.RotatableKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DataKeyRotationTest {

    private final SubjectId jane = SubjectId.of("1");
    private final WrappedKey original = new WrappedKey(new byte[] {1});
    private final Map<SubjectId, WrappedKey> stored = new HashMap<>(Map.of(jane, original));
    private final List<WrappedKey> evicted = new ArrayList<>();
    private final DataKeyRotation rotation =
            new DataKeyRotation(new FixedEngine(), new IdentityProvider(), new MapRepository(), evicted::add);

    @Test
    void keepsThePreviousKeyReadableDuringARenewal() {
        rotation.renew(jane);

        KeyRing ring = KeyRing.read(stored.get(jane));
        assertThat(ring.previous()).contains(original);
        assertThat(ring.current()).isNotEqualTo(original);
        assertThat(evicted).isEmpty();
    }

    @Test
    void refusesASecondRenewal() {
        rotation.renew(jane);

        assertThatThrownBy(() -> rotation.renew(jane)).isInstanceOf(KeyManagementException.class);
    }

    @Test
    void retiringDropsThePreviousKeyFromTheCache() {
        rotation.renew(jane);
        WrappedKey renewed = KeyRing.read(stored.get(jane)).current();

        rotation.retirePrevious(jane);

        assertThat(stored.get(jane)).isEqualTo(renewed);
        assertThat(evicted).containsExactly(original);
    }

    @Test
    void retiringWithoutARenewalChangesNothing() {
        rotation.retirePrevious(jane);

        assertThat(stored.get(jane)).isEqualTo(original);
        assertThat(evicted).isEmpty();
    }

    private static final class FixedEngine implements CipherEngine {
        public DataKey generateKey() {
            return new DataKey(new byte[] {9});
        }

        public byte[] encrypt(byte[] plaintext, DataKey key) {
            return plaintext;
        }

        public byte[] decrypt(byte[] encrypted, DataKey key) {
            return encrypted;
        }
    }

    private static final class IdentityProvider implements KeyManagementProvider {
        public WrappedKey wrap(DataKey key) {
            return new WrappedKey(key.bytes());
        }

        public DataKey unwrap(WrappedKey wrappedKey) {
            return new DataKey(wrappedKey.bytes());
        }
    }

    private final class MapRepository implements RotatableKeyRepository {
        public Optional<WrappedKey> find(SubjectId subjectId) {
            return Optional.ofNullable(stored.get(subjectId));
        }

        public WrappedKey saveIfAbsent(SubjectId subjectId, WrappedKey candidate) {
            return stored.computeIfAbsent(subjectId, id -> candidate);
        }

        public void destroy(SubjectId subjectId) {
            stored.remove(subjectId);
        }

        public List<SubjectId> findSubjectsWithKey(Optional<SubjectId> after, int limit) {
            return List.copyOf(stored.keySet());
        }

        public boolean replace(SubjectId subjectId, WrappedKey expected, WrappedKey replacement) {
            return stored.replace(subjectId, expected, replacement);
        }
    }
}
