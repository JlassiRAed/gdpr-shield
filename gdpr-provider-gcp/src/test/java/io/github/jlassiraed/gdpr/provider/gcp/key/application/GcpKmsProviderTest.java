package io.github.jlassiraed.gdpr.provider.gcp.key.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.cloud.kms.v1.DecryptResponse;
import com.google.cloud.kms.v1.KeyManagementServiceClient;
import com.google.protobuf.ByteString;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import org.junit.jupiter.api.Test;

class GcpKmsProviderTest {

    private final KeyManagementServiceClient client = mock(KeyManagementServiceClient.class);

    @Test
    void unwrapsWithKms() {
        when(client.decrypt("key", ByteString.copyFrom(new byte[] {9})))
                .thenReturn(DecryptResponse.newBuilder().setPlaintext(ByteString.copyFrom(new byte[] {1})).build());

        assertThat(new GcpKmsProvider(client, "key").unwrap(new WrappedKey(new byte[] {9})).bytes())
                .containsExactly(1);
    }
}
