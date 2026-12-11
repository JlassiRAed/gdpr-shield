package io.github.jlassiraed.gdpr.core.key.domain;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import java.nio.ByteBuffer;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class KeyRingTest {

    private static final byte[] MARKER = "gdprring".getBytes(US_ASCII);

    private final WrappedKey current = new WrappedKey(new byte[] {1, 2});
    private final WrappedKey previous = new WrappedKey(new byte[] {3, 4, 5});

    @Test
    void readsBackTheStoredRing() {
        KeyRing ring = new KeyRing(current, Optional.of(previous));

        assertThat(KeyRing.read(ring.stored())).isEqualTo(ring);
    }

    @Test
    void readsASingleKeyAsItIs() {
        assertThat(KeyRing.read(current)).isEqualTo(new KeyRing(current, Optional.empty()));
    }

    @Test
    void refusesATruncatedRing() {
        assertUnreadable(ByteBuffer.allocate(MARKER.length + 2).put(MARKER).array());
    }

    @Test
    void refusesANegativeLength() {
        assertUnreadable(ring(-1, new byte[] {1, 2}));
    }

    @Test
    void refusesALengthBeyondTheContent() {
        assertUnreadable(ring(10, new byte[] {1, 2}));
    }

    @Test
    void refusesAnEmptyPreviousKey() {
        assertUnreadable(ring(2, new byte[] {1, 2}));
    }

    private static byte[] ring(int currentLength, byte[] content) {
        return ByteBuffer.allocate(MARKER.length + Integer.BYTES + content.length)
                .put(MARKER)
                .putInt(currentLength)
                .put(content)
                .array();
    }

    private static void assertUnreadable(byte[] stored) {
        assertThatThrownBy(() -> KeyRing.read(new WrappedKey(stored)))
                .isInstanceOf(KeyManagementException.class)
                .hasMessage("Unreadable stored key ring");
    }
}
