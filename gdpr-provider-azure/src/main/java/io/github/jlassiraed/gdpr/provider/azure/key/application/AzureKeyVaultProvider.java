package io.github.jlassiraed.gdpr.provider.azure.key.application;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.azure.core.exception.AzureException;
import com.azure.security.keyvault.keys.cryptography.CryptographyClient;
import com.azure.security.keyvault.keys.cryptography.models.KeyWrapAlgorithm;
import com.azure.security.keyvault.keys.cryptography.models.WrapResult;
import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.ProviderCapability;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Envelope mode with an RSA key of Azure Key Vault. A wrapped key records the version of the key that
 * wrapped it, so that rotating the key in Azure keeps older data readable. Authentication belongs to
 * the clients: give them a managed identity.
 *
 * <p>Key Vault keeps deleted keys recoverable (soft delete): this affects erasure guarantees only if
 * the key encryption key itself is deleted.
 */
public final class AzureKeyVaultProvider implements KeyManagementProvider {

    private static final KeyWrapAlgorithm ALGORITHM = KeyWrapAlgorithm.RSA_OAEP_256;
    private static final char SEPARATOR = '\n';

    private final String keyId;
    private final Function<String, CryptographyClient> clients;
    private final Map<String, CryptographyClient> cache = new ConcurrentHashMap<>();

    /**
     * @param keyId identifier of the key without a version, such as
     *     {@code https://my-vault.vault.azure.net/keys/gdpr}
     * @param clients builds the client of a key identifier
     */
    public AzureKeyVaultProvider(String keyId, Function<String, CryptographyClient> clients) {
        this.keyId = Objects.requireNonNull(keyId);
        this.clients = Objects.requireNonNull(clients);
    }

    @Override
    public WrappedKey wrap(DataKey key) {
        WrapResult result = translatingErrors(() -> client(keyId).wrapKey(ALGORITHM, key.bytes()));
        String stored = result.getKeyId() + SEPARATOR + Base64.getEncoder().encodeToString(result.getEncryptedKey());
        return new WrappedKey(stored.getBytes(UTF_8));
    }

    @Override
    public DataKey unwrap(WrappedKey wrappedKey) {
        String stored = new String(wrappedKey.bytes(), UTF_8);
        int separator = stored.indexOf(SEPARATOR);
        // The identifier comes from the database: credentials must never be sent to another key.
        if (separator < 0 || !stored.startsWith(keyId + "/")) {
            throw new KeyManagementException("The wrapped key does not belong to the configured key", null);
        }
        byte[] encrypted = Base64.getDecoder().decode(stored.substring(separator + 1));
        CryptographyClient client = client(stored.substring(0, separator));
        return new DataKey(translatingErrors(() -> client.unwrapKey(ALGORITHM, encrypted).getKey()));
    }

    @Override
    public Set<ProviderCapability> capabilities() {
        return Set.of(ProviderCapability.WRAPPING, ProviderCapability.ROTATION, ProviderCapability.RECOVERY);
    }

    private CryptographyClient client(String identifier) {
        return cache.computeIfAbsent(identifier, clients);
    }

    private static <T> T translatingErrors(Supplier<T> call) {
        try {
            return call.get();
        } catch (AzureException e) {
            throw new KeyManagementException("Azure Key Vault request failed: " + e.getClass().getSimpleName(), null);
        }
    }
}
