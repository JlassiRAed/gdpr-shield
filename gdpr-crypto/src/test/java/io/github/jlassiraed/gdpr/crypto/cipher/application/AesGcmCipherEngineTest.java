package io.github.jlassiraed.gdpr.crypto.cipher.application;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AesGcmCipherEngineTest {

    private final AesGcmCipherEngine engine = new AesGcmCipherEngine();
    private final DataKey key = engine.generateKey();
    private final byte[] plaintext = "jane@example.com".getBytes(UTF_8);

    @Test
    void generatesDistinct256BitKeys() {
        assertThat(key.bytes()).hasSize(32).isNotEqualTo(engine.generateKey().bytes());
    }

    @Test
    void decryptsWhatItEncrypted() {
        assertThat(engine.decrypt(engine.encrypt(plaintext, key), key)).isEqualTo(plaintext);
    }

    @Test
    void neverProducesTheSameOutputTwice() {
        assertThat(engine.encrypt(plaintext, key)).isNotEqualTo(engine.encrypt(plaintext, key));
    }

    @Test
    void refusesAnotherKey() {
        byte[] encrypted = engine.encrypt(plaintext, key);

        assertThatThrownBy(() -> engine.decrypt(encrypted, engine.generateKey()))
                .isInstanceOf(CryptoException.class);
    }

    // Offsets: format version, nonce, ciphertext, authentication tag.
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 13, 44})
    void refusesAlteredData(int offset) {
        byte[] encrypted = engine.encrypt(plaintext, key);
        encrypted[offset] ^= 1;

        assertThatThrownBy(() -> engine.decrypt(encrypted, key)).isInstanceOf(CryptoException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5, 20})
    void refusesTruncatedData(int length) {
        byte[] truncated = Arrays.copyOf(engine.encrypt(plaintext, key), length);

        assertThatThrownBy(() -> engine.decrypt(truncated, key)).isInstanceOf(CryptoException.class);
    }

    @Test
    void refusesShorterKeys() {
        assertThatThrownBy(() -> engine.encrypt(plaintext, new DataKey(new byte[16])))
                .isInstanceOf(CryptoException.class);
    }
}
