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
import java.util.Optional;
import java.util.UUID;

/**
 * Delegated mode: each subject has its own Transit key and Vault encrypts the data, so no data key
 * ever leaves it. Erasure deletes the key inside Vault.
 *
 * <p>The repository holds no key material, only the name of each key and the tombstones. Names are
 * random, so that they reveal nothing about the subject in Vault paths and logs. Grant the token
 * {@code update} but not {@code create} on {@code transit/encrypt/gdpr-subject-*}, otherwise an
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
        String keyName = keys.find(subjectId)
                .map(VaultTransitSubjectCipher::nameOf)
                .orElseGet(() -> createKey(subjectId));
        return transit.encrypt(keyName, plaintext).getBytes(US_ASCII);
    }

    @Override
    public byte[] decrypt(byte[] encrypted, SubjectId subjectId) {
        String keyName = keys.find(subjectId)
                .map(VaultTransitSubjectCipher::nameOf)
                .orElseThrow(() -> new CryptoException("No key exists for this data subject"));
        return transit.decrypt(keyName, new String(encrypted, US_ASCII));
    }

    // Vault comes first: the tombstone drops the key name, so a retry after a Vault failure could not
    // find the key anymore. Until the tombstone is written, operations fail on the deleted key.
    @Override
    public void destroyKey(SubjectId subjectId) {
        Optional<String> keyName;
        try {
            keyName = keys.find(subjectId).map(VaultTransitSubjectCipher::nameOf);
        } catch (SubjectErasedException alreadyErased) {
            // Earlier versions wrote the tombstone first and named keys after the subject: a key may
            // remain from an erasure they left unfinished.
            transit.deleteKey(legacyKeyName(subjectId));
            return;
        }
        keyName.ifPresent(transit::deleteKey);
        keys.destroy(subjectId);
    }

    private String createKey(SubjectId subjectId) {
        String keyName = KEY_PREFIX + UUID.randomUUID();
        transit.createKey(keyName);
        WrappedKey stored;
        try {
            stored = keys.saveIfAbsent(subjectId, new WrappedKey(keyName.getBytes(US_ASCII)));
        } catch (SubjectErasedException erasedMeanwhile) {
            transit.deleteKey(keyName);
            throw erasedMeanwhile;
        }
        String winner = nameOf(stored);
        if (!winner.equals(keyName)) {
            // Another caller created the subject's key first.
            transit.deleteKey(keyName);
        }
        return winner;
    }

    private static String nameOf(WrappedKey stored) {
        return new String(stored.bytes(), US_ASCII);
    }

    private static String legacyKeyName(SubjectId subjectId) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((subjectId.tenant() + '\0' + subjectId.value()).getBytes(UTF_8));
            return KEY_PREFIX + HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new CryptoException("SHA-256 is not available", e);
        }
    }
}
