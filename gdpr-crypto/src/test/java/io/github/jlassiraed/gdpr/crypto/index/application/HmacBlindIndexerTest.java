package io.github.jlassiraed.gdpr.crypto.index.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class HmacBlindIndexerTest {

    private final byte[] oldKey = new byte[32];
    private final byte[] newKey = "0123456789abcdef0123456789abcdef".getBytes();
    private final byte[] value = {1, 2};

    @Test
    void separatesContextsAndStaysStable() {
        var indexer = new HmacBlindIndexer(newKey);

        assertThat(indexer.fingerprints("email", value))
                .isEqualTo(indexer.fingerprints("email", value))
                .isNotEqualTo(indexer.fingerprints("phone", value));
    }

    @Test
    void stillGivesTheFingerprintsOfPreviousKeys() {
        String former = new HmacBlindIndexer(oldKey).fingerprints("email", value).getFirst();

        assertThat(new HmacBlindIndexer(newKey, List.of(oldKey)).fingerprints("email", value))
                .hasSize(2)
                .endsWith(former);
    }
}
