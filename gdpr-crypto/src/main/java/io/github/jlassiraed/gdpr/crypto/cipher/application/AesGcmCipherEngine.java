package io.github.jlassiraed.gdpr.crypto.cipher.application;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.port.out.CipherEngine;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** AES-256-GCM. Output layout: format version (1 byte), nonce (12 bytes), ciphertext and tag. */
public final class AesGcmCipherEngine implements CipherEngine {

    private static final byte FORMAT_VERSION = 1;
    private static final int KEY_BYTES = 32;
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int HEADER_BYTES = 1 + NONCE_BYTES;

    private final SecureRandom random = new SecureRandom();

    @Override
    public DataKey generateKey() {
        return new DataKey(randomBytes(KEY_BYTES));
    }

    @Override
    public byte[] encrypt(byte[] plaintext, DataKey key) {
        // A new nonce per call is mandatory: reusing one with the same key breaks AES-GCM.
        byte[] nonce = randomBytes(NONCE_BYTES);
        try {
            byte[] ciphertext = cipher(Cipher.ENCRYPT_MODE, key, nonce).doFinal(plaintext);
            return ByteBuffer.allocate(HEADER_BYTES + ciphertext.length)
                    .put(FORMAT_VERSION)
                    .put(nonce)
                    .put(ciphertext)
                    .array();
        } catch (GeneralSecurityException e) {
            throw new CryptoException("Encryption failed", e);
        }
    }

    @Override
    public byte[] decrypt(byte[] encrypted, DataKey key) {
        if (encrypted.length < HEADER_BYTES || encrypted[0] != FORMAT_VERSION) {
            throw new CryptoException("Unknown encrypted data format");
        }
        byte[] nonce = new byte[NONCE_BYTES];
        ByteBuffer.wrap(encrypted, 1, NONCE_BYTES).get(nonce);
        try {
            return cipher(Cipher.DECRYPT_MODE, key, nonce)
                    .doFinal(encrypted, HEADER_BYTES, encrypted.length - HEADER_BYTES);
        } catch (GeneralSecurityException e) {
            throw new CryptoException("Decryption failed: wrong key or altered data", e);
        }
    }

    private Cipher cipher(int mode, DataKey key, byte[] nonce) throws GeneralSecurityException {
        byte[] keyBytes = key.bytes();
        if (keyBytes.length != KEY_BYTES) {
            throw new CryptoException("AES-256 requires a 256-bit key");
        }
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(TAG_BITS, nonce));
        return cipher;
    }

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        random.nextBytes(bytes);
        return bytes;
    }
}
