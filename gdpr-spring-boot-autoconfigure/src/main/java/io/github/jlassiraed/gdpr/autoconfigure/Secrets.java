package io.github.jlassiraed.gdpr.autoconfigure;

import java.util.Base64;

final class Secrets {

    private Secrets() {}

    static byte[] decode(String property, String base64) {
        try {
            return Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            // The cause is dropped: it may quote characters of the secret.
            throw new IllegalStateException(property + " is not valid Base64");
        }
    }
}
