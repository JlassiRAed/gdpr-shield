package io.github.jlassiraed.gdpr.provider.vault.key.application;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.jlassiraed.gdpr.provider.vault.key.domain.VaultConnection;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Imitates the Transit endpoints, for tests only. Accepts the token {@code test-token}. "Ciphertexts" are reversible and name the key that made them. */
public final class FakeVault implements AutoCloseable {

    private static final String TOKEN = "test-token";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    final Set<String> keys = ConcurrentHashMap.newKeySet();
    private final HttpServer server;

    public FakeVault() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.createContext("/v1/transit/", this::handle);
        server.start();
    }

    public VaultConnection connection() {
        URI address = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        return new VaultConnection(address, () -> TOKEN, Duration.ofSeconds(5));
    }

    public URI address() {
        return connection().address();
    }

    @Override
    public void close() {
        server.stop(0);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!TOKEN.equals(exchange.getRequestHeaders().getFirst("X-Vault-Token"))) {
                reply(exchange, 403, Map.of());
                return;
            }
            String[] path = exchange.getRequestURI().getPath().substring("/v1/transit/".length()).split("/");
            if (path[0].equals("keys")) {
                handleKey(exchange, path);
                return;
            }
            handleOperation(exchange, path[0], path[1]);
        }
    }

    private void handleKey(HttpExchange exchange, String[] path) throws IOException {
        String name = path[1];
        switch (exchange.getRequestMethod()) {
            case "GET" -> reply(exchange, keys.contains(name) ? 200 : 404, Map.of());
            case "DELETE" -> reply(exchange, keys.remove(name) ? 204 : 400, Map.of());
            default -> {
                keys.add(name);
                reply(exchange, 200, Map.of());
            }
        }
    }

    private void handleOperation(HttpExchange exchange, String operation, String name) throws IOException {
        JsonNode body = JSON.readTree(exchange.getRequestBody().readAllBytes());
        String prefix = "vault:v1:" + name + ":";
        if (operation.equals("encrypt")) {
            keys.add(name);
            reply(exchange, 200, Map.of("ciphertext", prefix + body.path("plaintext").asString()));
            return;
        }
        String ciphertext = body.path("ciphertext").asString();
        if (!keys.contains(name) || !ciphertext.startsWith(prefix)) {
            reply(exchange, 400, Map.of());
            return;
        }
        reply(exchange, 200, operation.equals("rewrap")
                ? Map.of("ciphertext", ciphertext)
                : Map.of("plaintext", ciphertext.substring(prefix.length())));
    }

    private static void reply(HttpExchange exchange, int status, Map<String, String> data) throws IOException {
        byte[] body = JSON.writeValueAsString(Map.of("data", data)).getBytes(UTF_8);
        exchange.sendResponseHeaders(status, status == 204 ? -1 : body.length);
        if (status != 204) {
            exchange.getResponseBody().write(body);
        }
    }
}
