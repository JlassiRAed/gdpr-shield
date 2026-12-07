package io.github.jlassiraed.gdpr.provider.vault.key.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.provider.vault.key.domain.VaultConnection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class VaultProviderTest {

    private final FakeVault vault = new FakeVault();
    private final SubjectId jane = SubjectId.of("jane@example.com");

    @AfterEach
    void stopVault() {
        vault.close();
    }

    @Test
    void wrapsAndUnwrapsADataKey() {
        vault.keys.add("kek");
        var provider = new VaultKeyManagementProvider(vault.connection(), "kek");

        WrappedKey wrapped = provider.wrap(new DataKey(new byte[] {1, 2, 3}));

        assertThat(provider.unwrap(wrapped).bytes()).containsExactly(1, 2, 3);
        assertThat(provider.unwrap(provider.rewrap(wrapped)).bytes()).containsExactly(1, 2, 3);
    }

    @Test
    void failsClosedWithoutAValidToken() {
        VaultConnection valid = vault.connection();
        var provider = new VaultKeyManagementProvider(
                new VaultConnection(valid.address(), () -> "wrong", valid.timeout()), "kek");

        assertThatThrownBy(() -> provider.wrap(new DataKey(new byte[] {1})))
                .isInstanceOf(KeyManagementException.class)
                .hasMessage("Vault request failed: status 403");
    }

    @Test
    void encryptsInVaultWithOneKeyPerSubjectAndDeletesItOnErasure() {
        var cipher = new VaultTransitSubjectCipher(vault.connection(), new Keys());

        byte[] encrypted = cipher.encrypt(new byte[] {7}, jane);

        assertThat(cipher.decrypt(encrypted, jane)).containsExactly(7);
        assertThat(vault.keys).singleElement().asString().doesNotContain("jane");

        cipher.destroyKey(jane);
        cipher.destroyKey(jane);

        assertThat(vault.keys).isEmpty();
        assertThatThrownBy(() -> cipher.encrypt(new byte[] {7}, jane))
                .isInstanceOf(SubjectErasedException.class);
    }

    /** Adapters may not depend on one another: a minimal repository of its own. */
    private static final class Keys implements SubjectKeyRepository {

        private final Map<SubjectId, WrappedKey> keys = new HashMap<>();
        private final Set<SubjectId> erased = new HashSet<>();

        @Override
        public Optional<WrappedKey> find(SubjectId subjectId) {
            if (erased.contains(subjectId)) {
                throw new SubjectErasedException();
            }
            return Optional.ofNullable(keys.get(subjectId));
        }

        @Override
        public WrappedKey saveIfAbsent(SubjectId subjectId, WrappedKey candidate) {
            return find(subjectId).orElseGet(() -> {
                keys.put(subjectId, candidate);
                return candidate;
            });
        }

        @Override
        public void destroy(SubjectId subjectId) {
            keys.remove(subjectId);
            erased.add(subjectId);
        }
    }
}
