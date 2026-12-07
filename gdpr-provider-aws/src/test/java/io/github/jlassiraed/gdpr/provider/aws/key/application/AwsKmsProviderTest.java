package io.github.jlassiraed.gdpr.provider.aws.key.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.kms.KmsClient;
import software.amazon.awssdk.services.kms.model.EncryptResponse;

class AwsKmsProviderTest {

    private final KmsClient client = mock(KmsClient.class);
    private final AwsKmsProvider provider = new AwsKmsProvider(client, "alias/gdpr");

    @Test
    @SuppressWarnings("unchecked")
    void wrapsWithKms() {
        when(client.encrypt(any(Consumer.class))).thenReturn(EncryptResponse.builder()
                .ciphertextBlob(SdkBytes.fromByteArray(new byte[] {9}))
                .build());

        assertThat(provider.wrap(new DataKey(new byte[] {1}))).isEqualTo(new WrappedKey(new byte[] {9}));
    }

    @Test
    @SuppressWarnings("unchecked")
    void translatesFailures() {
        when(client.decrypt(any(Consumer.class))).thenThrow(SdkClientException.create("unreachable"));

        assertThatThrownBy(() -> provider.unwrap(new WrappedKey(new byte[] {9})))
                .isInstanceOf(KeyManagementException.class);
    }
}
