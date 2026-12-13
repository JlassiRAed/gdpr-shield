package io.github.jlassiraed.gdpr.core.key.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.KeyRing;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.CipherEngine;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EnvelopeSubjectCipherTest {

    private final Map<SubjectId, WrappedKey> stored = new HashMap<>();
    private final EnvelopeSubjectCipher cipher =
            new EnvelopeSubjectCipher(new XorEngine(), new InvertingProvider(), new MapRepository());
    private final SubjectId jane = SubjectId.of("1");
    private final byte[] data = {10, 20, 30};

    @Test
    void createsOneKeyPerSubjectAndReusesIt() {
        cipher.encrypt(data, jane);
        WrappedKey first = stored.get(jane);
        cipher.encrypt(data, jane);
        cipher.encrypt(data, SubjectId.of("2"));

        assertThat(stored).hasSize(2).containsEntry(jane, first);
    }

    @Test
    void decryptsWithTheStoredKey() {
        assertThat(cipher.decrypt(cipher.encrypt(data, jane), jane)).isEqualTo(data);
    }

    @Test
    void neverCreatesAKeyToDecrypt() {
        assertThatThrownBy(() -> cipher.decrypt(data, jane)).isInstanceOf(CryptoException.class);
        assertThat(stored).isEmpty();
    }

    @Test
    void destroyingRemovesTheKey() {
        cipher.encrypt(data, jane);

        cipher.destroyKey(jane);

        assertThat(stored).isEmpty();
    }

    @Test
    void dropsEveryKeyOfTheSubjectFromTheCacheOnDestruction() {
        List<WrappedKey> evicted = new ArrayList<>();
        var cached = new EnvelopeSubjectCipher(new XorEngine(), new InvertingProvider(), new MapRepository(), evicted::add);
        WrappedKey current = new WrappedKey(new byte[] {1});
        WrappedKey previous = new WrappedKey(new byte[] {2});
        stored.put(jane, new KeyRing(current, Optional.of(previous)).stored());

        cached.destroyKey(jane);

        assertThat(evicted).containsExactly(current, previous);
    }

    private static final class XorEngine implements CipherEngine {
        private byte next = 1;

        public DataKey generateKey() {
            return new DataKey(new byte[] {next++});
        }

        public byte[] encrypt(byte[] plaintext, DataKey key) {
            byte[] result = plaintext.clone();
            for (int i = 0; i < result.length; i++) {
                result[i] ^= key.bytes()[0];
            }
            return result;
        }

        public byte[] decrypt(byte[] encrypted, DataKey key) {
            return encrypt(encrypted, key);
        }
    }

    private static final class InvertingProvider implements KeyManagementProvider {
        public WrappedKey wrap(DataKey key) {
            return new WrappedKey(new byte[] {(byte) ~key.bytes()[0]});
        }

        public DataKey unwrap(WrappedKey wrappedKey) {
            return new DataKey(new byte[] {(byte) ~wrappedKey.bytes()[0]});
        }
    }

    private final class MapRepository implements SubjectKeyRepository {
        public Optional<WrappedKey> find(SubjectId subjectId) {
            return Optional.ofNullable(stored.get(subjectId));
        }

        public WrappedKey saveIfAbsent(SubjectId subjectId, WrappedKey candidate) {
            return stored.computeIfAbsent(subjectId, id -> candidate);
        }

        public void destroy(SubjectId subjectId) {
            stored.remove(subjectId);
        }
    }
}
