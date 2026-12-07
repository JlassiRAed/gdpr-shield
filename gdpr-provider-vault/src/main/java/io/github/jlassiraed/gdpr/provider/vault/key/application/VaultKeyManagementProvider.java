package io.github.jlassiraed.gdpr.provider.vault.key.application;

import static java.nio.charset.StandardCharsets.US_ASCII;

import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.ProviderCapability;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.provider.vault.key.domain.VaultConnection;
import java.util.Objects;
import java.util.Set;

/**
 * Envelope mode: data keys are wrapped by a Transit key that never leaves Vault, and encryption stays
 * local. The Transit key must already exist.
 */
public final class VaultKeyManagementProvider implements KeyManagementProvider {

    private final VaultTransit transit;
    private final String keyName;

    public VaultKeyManagementProvider(VaultConnection connection, String keyName) {
        this.transit = new VaultTransit(connection);
        this.keyName = Objects.requireNonNull(keyName);
    }

    @Override
    public WrappedKey wrap(DataKey key) {
        return toWrappedKey(transit.encrypt(keyName, key.bytes()));
    }

    @Override
    public DataKey unwrap(WrappedKey wrappedKey) {
        return new DataKey(transit.decrypt(keyName, ciphertextOf(wrappedKey)));
    }

    @Override
    public WrappedKey rewrap(WrappedKey wrappedKey) {
        return toWrappedKey(transit.rewrap(keyName, ciphertextOf(wrappedKey)));
    }

    @Override
    public Set<ProviderCapability> capabilities() {
        return Set.of(ProviderCapability.WRAPPING, ProviderCapability.ROTATION);
    }

    private static WrappedKey toWrappedKey(String ciphertext) {
        return new WrappedKey(ciphertext.getBytes(US_ASCII));
    }

    private static String ciphertextOf(WrappedKey wrappedKey) {
        return new String(wrappedKey.bytes(), US_ASCII);
    }
}
