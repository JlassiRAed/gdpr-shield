package io.github.jlassiraed.gdpr.crypto.index.application;

import static java.nio.charset.StandardCharsets.UTF_8;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.protection.port.out.BlindIndexer;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.List;
import java.util.stream.Stream;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * HMAC-SHA-256 fingerprints. To rotate the key, give the new one as current and keep the former ones
 * as previous until every record was saved again.
 */
public final class HmacBlindIndexer implements BlindIndexer {

    private static final String ALGORITHM = "HmacSHA256";
    private static final int MINIMUM_KEY_BYTES = 32;

    private final List<SecretKeySpec> keys;

    public HmacBlindIndexer(byte[] currentKey) {
        this(currentKey, List.of());
    }

    public HmacBlindIndexer(byte[] currentKey, List<byte[]> previousKeys) {
        this.keys = Stream.concat(Stream.of(currentKey), previousKeys.stream())
                .map(HmacBlindIndexer::toKey)
                .toList();
    }

    @Override
    public List<String> fingerprints(String context, byte[] value) {
        return keys.stream()
                .map(key -> fingerprint(key, context, value))
                .toList();
    }

    private static String fingerprint(SecretKeySpec key, String context, byte[] value) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            mac.update(context.getBytes(UTF_8));
            // Separates the context from the value, so that they cannot be shifted into each other.
            mac.update((byte) 0);
            return Base64.getEncoder().encodeToString(mac.doFinal(value));
        } catch (GeneralSecurityException e) {
            throw new CryptoException("Cannot compute a fingerprint", e);
        }
    }

    private static SecretKeySpec toKey(byte[] bytes) {
        if (bytes.length < MINIMUM_KEY_BYTES) {
            throw new IllegalArgumentException("A blind index key must be at least 256 bits long");
        }
        return new SecretKeySpec(bytes, ALGORITHM);
    }
}
