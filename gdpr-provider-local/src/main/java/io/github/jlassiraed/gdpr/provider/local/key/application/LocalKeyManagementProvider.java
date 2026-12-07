package io.github.jlassiraed.gdpr.provider.local.key.application;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.ProviderCapability;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import java.security.GeneralSecurityException;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/**
 * Wraps data keys (AES Key Wrap, RFC 3394) with a key held by the application. Meant for
 * development: in production the key encryption key belongs in a KMS.
 */
public final class LocalKeyManagementProvider implements KeyManagementProvider {

    private static final int KEY_ENCRYPTION_KEY_BYTES = 32;

    private final SecretKey current;
    private final List<SecretKey> readable;

    public LocalKeyManagementProvider(byte[] keyEncryptionKey) {
        this(keyEncryptionKey, List.of());
    }

    /**
     * @param previousKeys former key encryption keys, still able to unwrap until every data key was
     *     re-wrapped
     */
    public LocalKeyManagementProvider(byte[] keyEncryptionKey, List<byte[]> previousKeys) {
        this.current = toKey(keyEncryptionKey);
        this.readable = Stream.concat(Stream.of(current), previousKeys.stream().map(LocalKeyManagementProvider::toKey))
                .toList();
    }

    @Override
    public WrappedKey wrap(DataKey key) {
        try {
            Cipher cipher = cipher(Cipher.WRAP_MODE, current);
            return new WrappedKey(cipher.wrap(new SecretKeySpec(key.bytes(), "AES")));
        } catch (GeneralSecurityException e) {
            throw new KeyManagementException("Cannot wrap the data key", e);
        }
    }

    // AES Key Wrap checks integrity, so a wrong key encryption key is always refused.
    @Override
    public DataKey unwrap(WrappedKey wrappedKey) {
        GeneralSecurityException refusal = null;
        for (SecretKey keyEncryptionKey : readable) {
            try {
                Cipher cipher = cipher(Cipher.UNWRAP_MODE, keyEncryptionKey);
                return new DataKey(cipher.unwrap(wrappedKey.bytes(), "AES", Cipher.SECRET_KEY).getEncoded());
            } catch (GeneralSecurityException e) {
                refusal = e;
            }
        }
        throw new KeyManagementException("Cannot unwrap the data key", refusal);
    }

    @Override
    public Set<ProviderCapability> capabilities() {
        return Set.of(ProviderCapability.WRAPPING, ProviderCapability.ROTATION);
    }

    private static SecretKey toKey(byte[] bytes) {
        if (bytes.length != KEY_ENCRYPTION_KEY_BYTES) {
            throw new IllegalArgumentException("The key encryption key must be 256 bits long");
        }
        return new SecretKeySpec(bytes, "AES");
    }

    private static Cipher cipher(int mode, SecretKey keyEncryptionKey) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AESWrap");
        cipher.init(mode, keyEncryptionKey);
        return cipher;
    }
}
