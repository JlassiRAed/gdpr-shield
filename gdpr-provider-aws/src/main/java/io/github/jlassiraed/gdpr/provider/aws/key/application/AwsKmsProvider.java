package io.github.jlassiraed.gdpr.provider.aws.key.application;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.ProviderCapability;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.kms.KmsClient;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Envelope mode with a symmetric key of AWS KMS. Authentication and timeouts belong to the client: give
 * it an IAM role.
 */
public final class AwsKmsProvider implements KeyManagementProvider {

    private final KmsClient client;
    private final String keyId;

    public AwsKmsProvider(KmsClient client, String keyId) {
        this.client = Objects.requireNonNull(client);
        this.keyId = Objects.requireNonNull(keyId);
    }

    @Override
    public WrappedKey wrap(DataKey key) {
        return new WrappedKey(translatingErrors(() -> client.encrypt(request -> request
                        .keyId(keyId)
                        .plaintext(SdkBytes.fromByteArray(key.bytes()))))
                .ciphertextBlob()
                .asByteArray());
    }

    @Override
    public DataKey unwrap(WrappedKey wrappedKey) {
        // Naming the key refuses a ciphertext made with another one.
        return new DataKey(translatingErrors(() -> client.decrypt(request -> request
                        .keyId(keyId)
                        .ciphertextBlob(SdkBytes.fromByteArray(wrappedKey.bytes()))))
                .plaintext()
                .asByteArray());
    }

    @Override
    public Set<ProviderCapability> capabilities() {
        return Set.of(ProviderCapability.WRAPPING, ProviderCapability.ROTATION, ProviderCapability.RECOVERY);
    }

    private static <T> T translatingErrors(Supplier<T> call) {
        try {
            return call.get();
        } catch (SdkException e) {
            throw new KeyManagementException("AWS KMS request failed: " + e.getClass().getSimpleName(), null);
        }
    }
}
