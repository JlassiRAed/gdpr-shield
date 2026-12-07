package io.github.jlassiraed.gdpr.core.protection.application;

import static java.nio.charset.StandardCharsets.UTF_8;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.port.out.BlindIndexer;
import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
import io.github.jlassiraed.gdpr.core.shared.Fields;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * One encrypted field.
 *
 * @param source the field holding the clear value
 * @param target the field holding the encrypted value; the source itself when encrypting in place
 * @param index the field holding the fingerprint of a searchable value
 * @param paddedTo block size hiding the length of the value, or zero
 */
record ProtectedField(
        Field source, Field target, Optional<Field> index, ValueCodec<Object> codec, int paddedTo) {

    // Tell encrypted values apart from clear ones. Base64 has no colon, so the two never mix up.
    private static final String PREFIX = "gdpr:";
    private static final String PADDED_PREFIX = PREFIX + "p:";

    /** @param indexer empty when none is configured, which searchable fields refuse */
    List<FieldWrite> protect(
            Object entity, SubjectCipher cipher, Optional<BlindIndexer> indexer, SubjectId subjectId) {
        Object value = Fields.read(source, entity);
        if (value == null) {
            // In place, null means the value was removed: its fingerprint must go with it.
            return isInPlace()
                    ? index.stream().map(field -> new FieldWrite(field, null)).toList()
                    : List.of();
        }
        if (isInPlace() && isEncrypted(value)) {
            // The prefix alone proves nothing: typed by a user, it must not let clear text through.
            decrypt((String) value, cipher, subjectId);
            return List.of();
        }
        List<FieldWrite> writes = new ArrayList<>();
        writes.add(new FieldWrite(target, encrypt(value, cipher, subjectId)));
        index.ifPresent(field -> writes.add(
                new FieldWrite(field, fingerprints(indexer, subjectId.tenant(), value).getFirst())));
        if (!isInPlace()) {
            writes.add(new FieldWrite(source, null));
        }
        return writes;
    }

    List<FieldWrite> reveal(Object entity, SubjectCipher cipher, SubjectId subjectId) {
        Object stored = Fields.read(target, entity);
        if (!isEncrypted(stored)) {
            return List.of();
        }
        FieldWrite clear = new FieldWrite(source, decrypt((String) stored, cipher, subjectId));
        return isInPlace() ? List.of(clear) : List.of(clear, new FieldWrite(target, null));
    }

    /** A moved field is clear as soon as its source holds a value; an in-place one, unless encrypted. */
    boolean holdsClearValue(Object entity) {
        Object value = Fields.read(source, entity);
        return value != null && !(isInPlace() && isEncrypted(value));
    }

    List<String> fingerprints(Optional<BlindIndexer> indexer, String tenant, Object value) {
        String context = tenant + '\0' + source.getDeclaringClass().getName() + '.' + source.getName();
        return indexer
                .orElseThrow(() -> new CryptoException(
                        "Field " + source.getName() + " is searchable: configure a blind indexer"))
                .fingerprints(context, encode(value));
    }

    private boolean isInPlace() {
        return source.equals(target);
    }

    private static boolean isEncrypted(Object value) {
        return value instanceof String text && text.startsWith(PREFIX);
    }

    private String encrypt(Object value, SubjectCipher cipher, SubjectId subjectId) {
        boolean padded = paddedTo > 0;
        byte[] encoded = encode(value);
        byte[] encrypted = cipher.encrypt(bind(padded ? pad(encoded) : encoded), subjectId);
        return (padded ? PADDED_PREFIX : PREFIX) + Base64.getEncoder().encodeToString(encrypted);
    }

    private Object decrypt(String stored, SubjectCipher cipher, SubjectId subjectId) {
        boolean padded = stored.startsWith(PADDED_PREFIX);
        String encoded = stored.substring((padded ? PADDED_PREFIX : PREFIX).length());
        byte[] content = unbind(cipher.decrypt(fromBase64(encoded), subjectId));
        return decode(padded ? unpad(content) : content);
    }

    // Length of the value, the value, then zeros up to the next block.
    private byte[] pad(byte[] value) {
        int length = Integer.BYTES + value.length;
        int paddedLength = Math.multiplyExact(Math.ceilDiv(length, paddedTo), paddedTo);
        return ByteBuffer.allocate(paddedLength).putInt(value.length).put(value).array();
    }

    private static byte[] unpad(byte[] padded) {
        int length = ByteBuffer.wrap(padded).getInt();
        return Arrays.copyOfRange(padded, Integer.BYTES, Integer.BYTES + length);
    }

    // The field name is encrypted with the value, so a value copied into another field is refused.
    private byte[] binding() {
        return (target.getName() + '\0').getBytes(UTF_8);
    }

    private byte[] bind(byte[] value) {
        byte[] binding = binding();
        return ByteBuffer.allocate(binding.length + value.length).put(binding).put(value).array();
    }

    private byte[] unbind(byte[] payload) {
        byte[] binding = binding();
        if (payload.length < binding.length
                || !Arrays.equals(payload, 0, binding.length, binding, 0, binding.length)) {
            throw new CryptoException(
                    "The value of field " + source.getName() + " belongs to another field");
        }
        return Arrays.copyOfRange(payload, binding.length, payload.length);
    }

    private byte[] fromBase64(String text) {
        try {
            return Base64.getDecoder().decode(text);
        } catch (IllegalArgumentException e) {
            throw new CryptoException("Unreadable encrypted value in field " + source.getName());
        }
    }

    // Codec errors are not chained: their messages often quote the clear value.
    private byte[] encode(Object value) {
        try {
            return codec.encode(value);
        } catch (RuntimeException e) {
            throw new CryptoException("Cannot encode field " + source.getName());
        }
    }

    private Object decode(byte[] bytes) {
        try {
            return codec.decode(bytes);
        } catch (RuntimeException e) {
            throw new CryptoException("Cannot decode field " + source.getName());
        }
    }
}
