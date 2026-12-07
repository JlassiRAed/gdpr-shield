package io.github.jlassiraed.gdpr.provider.azure.key.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.azure.security.keyvault.keys.cryptography.CryptographyClient;
import com.azure.security.keyvault.keys.cryptography.models.KeyWrapAlgorithm;
import com.azure.security.keyvault.keys.cryptography.models.UnwrapResult;
import com.azure.security.keyvault.keys.cryptography.models.WrapResult;
import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AzureKeyVaultProviderTest {

    private static final String KEY = "https://vault.test/keys/gdpr";

    private final CryptographyClient client = mock(CryptographyClient.class);
    private final List<String> requested = new ArrayList<>();
    private final AzureKeyVaultProvider provider = new AzureKeyVaultProvider(KEY, identifier -> {
        requested.add(identifier);
        return client;
    });

    @Test
    void unwrapsWithTheVersionThatWrapped() {
        WrapResult wrapResult = mock(WrapResult.class);
        when(wrapResult.getKeyId()).thenReturn(KEY + "/v1");
        when(wrapResult.getEncryptedKey()).thenReturn(new byte[] {9});
        UnwrapResult unwrapResult = mock(UnwrapResult.class);
        when(unwrapResult.getKey()).thenReturn(new byte[] {1});
        when(client.wrapKey(eq(KeyWrapAlgorithm.RSA_OAEP_256), any(byte[].class))).thenReturn(wrapResult);
        when(client.unwrapKey(KeyWrapAlgorithm.RSA_OAEP_256, new byte[] {9})).thenReturn(unwrapResult);

        WrappedKey wrapped = provider.wrap(new DataKey(new byte[] {1}));

        assertThat(provider.unwrap(wrapped).bytes()).containsExactly(1);
        assertThat(requested).containsExactly(KEY, KEY + "/v1");
    }

    @Test
    void refusesAKeyOfAnotherVault() {
        WrappedKey foreign = new WrappedKey("https://other.test/keys/gdpr/v1\nCQ==".getBytes());

        assertThatThrownBy(() -> provider.unwrap(foreign)).isInstanceOf(KeyManagementException.class);
        assertThat(requested).isEmpty();
    }
}
