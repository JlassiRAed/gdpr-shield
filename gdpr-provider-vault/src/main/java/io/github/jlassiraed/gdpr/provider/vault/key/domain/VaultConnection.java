package io.github.jlassiraed.gdpr.provider.vault.key.domain;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * How to reach Vault.
 *
 * @param address base address, for example {@code https://vault.example.com:8200}
 * @param token read before every request, so that a renewed token is picked up
 * @param timeout limit of every connection and request
 */
public record VaultConnection(URI address, Supplier<String> token, Duration timeout) {

    public VaultConnection {
        Objects.requireNonNull(address);
        Objects.requireNonNull(token);
        Objects.requireNonNull(timeout);
    }
}
