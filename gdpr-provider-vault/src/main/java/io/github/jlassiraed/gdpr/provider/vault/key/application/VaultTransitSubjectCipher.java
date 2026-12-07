package io.github.jlassiraed.gdpr.provider.vault.key.application;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.nio.charset.StandardCharsets.UTF_8;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.provider.vault.key.domain.VaultConnection;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Delegated mode: each subject has its own Transit key and Vault encrypts the data, so no data key
 * ever leaves it. Erasure deletes the key inside Vault.
 *
 * <p>The repository holds no key material, only the name of each key and the tombstones. Grant the
 * token {@code update} but not {@code create} on {@code transit/encrypt/gdpr-subject-*}, otherwise an
 * encryption racing with an erasure could create the key again.
 */
public final class VaultTransitSubjectCipher implements SubjectCipher {

    private static final String KEY_PREFIX = "gdpr-subject-";

    private final VaultTransit transit;
    private final SubjectKeyRepository keys;

    public VaultTransitSubjectCipher(VaultConnection connection, SubjectKeyRepository keys) {
        this.transit = new VaultTransit(connection);
        this.keys = Objects.requireNonNull(keys);
    }

    @Override
    public byte[] encrypt(byte[] plaintext, SubjectId subjectId) {
        String keyName = keyName(subjectId);
        if (keys.find(subjectId).isEmpty()) {
            createKey(keyName, subjectId);
        }
        return transit.encrypt(keyName, plaintext).getBytes(US_ASCII);
    }

    @Override
    public byte[] decrypt(byte[] encrypted, SubjectId subjectId) {
        if (keys.find(subjectId).isEmpty()) {
            throw new CryptoException("No key exists for this data subject");
        }
        return transit.decrypt(keyName(subjectId), new String(encrypted, US_ASCII));
    }

    // The tombstone comes first: if Vault fails, nothing is encrypted anymore and a retry completes it.
    @Override
    public void destroyKey(SubjectId subjectId) {
        keys.destroy(subjectId);
        transit.deleteKey(keyName(subjectId));
    }

    private void createKey(String keyName, SubjectId subjectId) {
        transit.createKey(keyName);
        try {
            keys.saveIfAbsent(subjectId, new WrappedKey(keyName.getBytes(US_ASCII)));
        } catch (SubjectErasedException erasedMeanwhile) {
            transit.deleteKey(keyName);
            throw erasedMeanwhile;
        }
    }

    // Key names appear in Vault paths and logs: the subject identifier must not.
    private static String keyName(SubjectId subjectId) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((subjectId.tenant() + '\0' + subjectId.value()).getBytes(UTF_8));
            return KEY_PREFIX + HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new CryptoException("SHA-256 is not available", e);
        }
    }
}
