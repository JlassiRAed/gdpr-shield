package io.github.jlassiraed.gdpr.provider.vault.key.application;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.provider.vault.key.domain.VaultConnection;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.Map;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The few operations of the Vault Transit engine, mounted at {@code transit}, used by the library. */
final class VaultTransit {

    private static final int NOT_FOUND = 404;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final VaultConnection connection;
    private final HttpClient http;

    VaultTransit(VaultConnection connection) {
        this.connection = connection;
        this.http = HttpClient.newBuilder().connectTimeout(connection.timeout()).build();
    }

    String encrypt(String keyName, byte[] plaintext) {
        String encoded = Base64.getEncoder().encodeToString(plaintext);
        return post("encrypt/" + keyName, Map.of("plaintext", encoded)).path("ciphertext").asString();
    }

    byte[] decrypt(String keyName, String ciphertext) {
        JsonNode data = post("decrypt/" + keyName, Map.of("ciphertext", ciphertext));
        return Base64.getDecoder().decode(data.path("plaintext").asString());
    }

    String rewrap(String keyName, String ciphertext) {
        return post("rewrap/" + keyName, Map.of("ciphertext", ciphertext)).path("ciphertext").asString();
    }

    /** Has no effect if the key already exists. */
    void createKey(String keyName) {
        post("keys/" + keyName, Map.of());
    }

    /** Vault refuses to delete a key until deletion is explicitly allowed. */
    void deleteKey(String keyName) {
        if (send(request("keys/" + keyName).GET()).statusCode() == NOT_FOUND) {
            return;
        }
        post("keys/" + keyName + "/config", Map.of("deletion_allowed", true));
        check(send(request("keys/" + keyName).DELETE()));
    }

    private JsonNode post(String path, Map<String, ?> body) {
        HttpRequest.BodyPublisher json = HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body));
        HttpResponse<String> response = check(send(request(path).POST(json)));
        try {
            return JSON.readTree(response.body()).path("data");
        } catch (JacksonException e) {
            throw failure("unreadable response");
        }
    }

    private HttpRequest.Builder request(String path) {
        URI uri = URI.create(connection.address().toString().replaceAll("/+$", "") + "/v1/transit/" + path);
        return HttpRequest.newBuilder(uri)
                .timeout(connection.timeout())
                .header("X-Vault-Token", connection.token().get());
    }

    private HttpResponse<String> send(HttpRequest.Builder request) {
        try {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw failure(e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw failure("interrupted");
        }
    }

    // The body is never reported: it may quote what was sent.
    private static HttpResponse<String> check(HttpResponse<String> response) {
        if (response.statusCode() / 100 != 2) {
            throw failure("status " + response.statusCode());
        }
        return response;
    }

    private static KeyManagementException failure(String reason) {
        return new KeyManagementException("Vault request failed: " + reason, null);
    }
}
