package io.github.jlassiraed.gdpr.adapter.actuator.health.application;

import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

/** Up when the provider can wrap a throwaway key and unwrap it again. */
public final class KeyProviderHealthIndicator implements HealthIndicator {

    private static final int KEY_BYTES = 32;

    private final KeyManagementProvider provider;
    private final SecureRandom random = new SecureRandom();

    public KeyProviderHealthIndicator(KeyManagementProvider provider) {
        this.provider = Objects.requireNonNull(provider);
    }

    @Override
    public Health health() {
        byte[] probe = new byte[KEY_BYTES];
        random.nextBytes(probe);
        try {
            DataKey unwrapped = provider.unwrap(provider.wrap(new DataKey(probe)));
            return Arrays.equals(probe, unwrapped.bytes())
                    ? Health.up().withDetail("capabilities", provider.capabilities()).build()
                    : Health.down().build();
        } catch (RuntimeException e) {
            // Only the type of the failure is shown: health details may be publicly readable.
            return Health.down().withDetail("error", e.getClass().getSimpleName()).build();
        }
    }
}
