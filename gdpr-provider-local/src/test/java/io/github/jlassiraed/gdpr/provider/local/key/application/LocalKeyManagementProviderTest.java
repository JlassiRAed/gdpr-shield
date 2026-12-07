package io.github.jlassiraed.gdpr.provider.local.key.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class LocalKeyManagementProviderTest {

    private final LocalKeyManagementProvider provider = providerWithKeyOf((byte) 1);
    private final DataKey dataKey = new DataKey(filled((byte) 7));

    @Test
    void unwrapsWhatItWrapped() {
        WrappedKey wrapped = provider.wrap(dataKey);

        assertThat(wrapped.bytes()).isNotEqualTo(dataKey.bytes());
        assertThat(provider.unwrap(wrapped).bytes()).isEqualTo(dataKey.bytes());
    }

    @Test
    void refusesAKeyWrappedByAnotherKey() {
        WrappedKey wrapped = provider.wrap(dataKey);

        assertThatThrownBy(() -> providerWithKeyOf((byte) 2).unwrap(wrapped))
                .isInstanceOf(KeyManagementException.class);
    }

    @Test
    void requiresA256BitKeyEncryptionKey() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LocalKeyManagementProvider(new byte[16]));
    }

    private static LocalKeyManagementProvider providerWithKeyOf(byte filler) {
        return new LocalKeyManagementProvider(filled(filler));
    }

    private static byte[] filled(byte filler) {
        byte[] bytes = new byte[32];
        Arrays.fill(bytes, filler);
        return bytes;
    }
}
