package io.github.jlassiraed.gdpr.provider.gcp.key.application;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.ProviderCapability;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import com.google.api.gax.rpc.ApiException;
import com.google.cloud.kms.v1.KeyManagementServiceClient;
import com.google.protobuf.ByteString;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Envelope mode with a symmetric key of Google Cloud KMS. Authentication and timeouts belong to the
 * client, which uses the application default credentials, such as a workload identity.
 */
public final class GcpKmsProvider implements KeyManagementProvider {

    private final KeyManagementServiceClient client;
    private final String keyName;

    /** @param keyName {@code projects/*&#47;locations/*&#47;keyRings/*&#47;cryptoKeys/*} */
    public GcpKmsProvider(KeyManagementServiceClient client, String keyName) {
        this.client = Objects.requireNonNull(client);
        this.keyName = Objects.requireNonNull(keyName);
    }

    @Override
    public WrappedKey wrap(DataKey key) {
        return new WrappedKey(translatingErrors(() -> client.encrypt(keyName, ByteString.copyFrom(key.bytes())))
                .getCiphertext()
                .toByteArray());
    }

    @Override
    public DataKey unwrap(WrappedKey wrappedKey) {
        return new DataKey(translatingErrors(
                        () -> client.decrypt(keyName, ByteString.copyFrom(wrappedKey.bytes())))
                .getPlaintext()
                .toByteArray());
    }

    @Override
    public Set<ProviderCapability> capabilities() {
        return Set.of(ProviderCapability.WRAPPING, ProviderCapability.ROTATION, ProviderCapability.RECOVERY);
    }

    private static <T> T translatingErrors(Supplier<T> call) {
        try {
            return call.get();
        } catch (ApiException e) {
            throw new KeyManagementException("Google Cloud KMS request failed: " + e.getClass().getSimpleName(), null);
        }
    }
}
