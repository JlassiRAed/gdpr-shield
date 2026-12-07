package io.github.jlassiraed.gdpr.core.key.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class CachingKeyManagementProviderTest {

    /** A clock moved by hand. */
    private static final class ManualClock extends Clock {

        private Instant now = Instant.EPOCH;

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private final AtomicInteger calls = new AtomicInteger();
    private final ManualClock clock = new ManualClock();
    private final CachingKeyManagementProvider cache =
            new CachingKeyManagementProvider(counting(), Duration.ofMinutes(1), 1, clock);
    private final WrappedKey first = new WrappedKey(new byte[] {1});

    @Test
    void asksTheProviderOnceUntilExpiryOrEviction() {
        cache.unwrap(first);
        cache.unwrap(first);
        assertThat(calls).hasValue(1);

        clock.now = clock.now.plus(Duration.ofMinutes(2));
        cache.unwrap(first);
        cache.evict(first);
        cache.unwrap(first);

        assertThat(calls).hasValue(3);
    }

    @Test
    void holdsNoMoreThanItsMaximumSize() {
        cache.unwrap(first);
        cache.unwrap(new WrappedKey(new byte[] {2}));
        cache.unwrap(first);

        assertThat(calls).hasValue(3);
    }

    private KeyManagementProvider counting() {
        return new KeyManagementProvider() {
            @Override
            public WrappedKey wrap(DataKey key) {
                return new WrappedKey(key.bytes());
            }

            @Override
            public DataKey unwrap(WrappedKey wrappedKey) {
                calls.incrementAndGet();
                return new DataKey(wrappedKey.bytes());
            }
        };
    }
}
