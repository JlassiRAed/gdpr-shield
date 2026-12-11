package io.github.jlassiraed.gdpr.core.key.domain;

import static java.nio.charset.StandardCharsets.US_ASCII;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * The data keys of a subject: the current one, and during a renewal the previous one, still needed to
 * read what has not been encrypted again. Both are stored together as one {@link WrappedKey}; a
 * single key is stored as it is, so that keys written before renewals existed stay readable.
 */
public record KeyRing(WrappedKey current, Optional<WrappedKey> previous) {

    // Long enough never to start a wrapped key by chance.
    private static final byte[] MARKER = "gdprring".getBytes(US_ASCII);

    public KeyRing {
        Objects.requireNonNull(current);
        Objects.requireNonNull(previous);
    }

    public static KeyRing read(WrappedKey stored) {
        byte[] bytes = stored.bytes();
        if (bytes.length < MARKER.length || !Arrays.equals(bytes, 0, MARKER.length, MARKER, 0, MARKER.length)) {
            return new KeyRing(stored, Optional.empty());
        }
        ByteBuffer content = ByteBuffer.wrap(bytes, MARKER.length, bytes.length - MARKER.length);
        // The stored value comes from a database: a corrupted one must fail as a key error.
        if (content.remaining() < Integer.BYTES) {
            throw unreadable();
        }
        int currentLength = content.getInt();
        if (currentLength <= 0 || currentLength >= content.remaining()) {
            throw unreadable();
        }
        byte[] current = new byte[currentLength];
        content.get(current);
        byte[] previous = new byte[content.remaining()];
        content.get(previous);
        return new KeyRing(new WrappedKey(current), Optional.of(new WrappedKey(previous)));
    }

    public WrappedKey stored() {
        if (previous.isEmpty()) {
            return current;
        }
        byte[] first = current.bytes();
        byte[] second = previous.get().bytes();
        return new WrappedKey(ByteBuffer.allocate(MARKER.length + Integer.BYTES + first.length + second.length)
                .put(MARKER)
                .putInt(first.length)
                .put(first)
                .put(second)
                .array());
    }

    public Stream<WrappedKey> keys() {
        return Stream.concat(Stream.of(current), previous.stream());
    }

    public KeyRing map(UnaryOperator<WrappedKey> change) {
        return new KeyRing(change.apply(current), previous.map(change));
    }

    private static KeyManagementException unreadable() {
        return new KeyManagementException("Unreadable stored key ring", null);
    }
}
