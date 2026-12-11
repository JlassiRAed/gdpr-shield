package io.github.jlassiraed.gdpr.autoconfigure;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Settings under {@code gdpr} in {@code application.yml}. */
@ConfigurationProperties("gdpr")
public record GdprProperties(Local local, Security security, Vault vault, Azure azure, Cache cache,
        BlindIndex blindIndex, Aws aws, Gcp gcp, @DefaultValue Purge purge) {

    /**
     * Removal of the data of erased subjects, disabled unless {@code enabled}.
     *
     * @param delay how long after the erasure the data is removed
     * @param cron when the purge runs, as a Spring cron expression
     */
    public record Purge(
            @DefaultValue("false") boolean enabled,
            @DefaultValue("30d") Duration delay,
            @DefaultValue("0 0 3 * * *") String cron) {}

    /** @param keyId identifier, ARN or alias of the KMS key; setting it enables AWS KMS */
    public record Aws(String keyId, @DefaultValue("5s") Duration timeout) {}

    /** @param keyName full resource name of the Cloud KMS key; setting it enables Google Cloud KMS */
    public record Gcp(String keyName) {}

    /**
     * @param key HMAC key of at least 256 bits, in Base64, independent of the encryption keys
     * @param previousKeys former keys, still searched until the data is saved again
     */
    public record BlindIndex(String key, @DefaultValue List<String> previousKeys) {

        @Override
        public String toString() {
            return "BlindIndex[key=***]";
        }
    }

    /**
     * Cache of unwrapped data keys, disabled unless {@code timeToLive} is set.
     *
     * @param timeToLive how long a key stays in memory
     * @param maximumSize how many keys are held at most
     */
    public record Cache(Duration timeToLive, @DefaultValue("1000") int maximumSize) {}

    /**
     * @param address base address of Vault; setting it enables Vault
     * @param token token; prefer {@code tokenFile}
     * @param tokenFile file holding the token, read before each request, as written by Vault Agent
     * @param keyName Transit key wrapping the data keys, in envelope mode
     */
    public record Vault(
            URI address,
            String token,
            Path tokenFile,
            @DefaultValue("gdpr") String keyName,
            @DefaultValue("envelope") Mode mode,
            @DefaultValue("5s") Duration timeout) {

        /** Where encryption happens: locally with a wrapped data key, or inside Vault. */
        public enum Mode {
            ENVELOPE,
            DELEGATED
        }

        @Override
        public String toString() {
            return "Vault[address=" + address + ", mode=" + mode + ", token=***]";
        }
    }

    /** @param keyId identifier of the Key Vault key, without a version; setting it enables Azure */
    public record Azure(String keyId, @DefaultValue("5s") Duration timeout) {}

    /**
     * @param issuers the trusted token issuers, each with the tenant its subjects belong to
     * @param erasureAuthority authority required to erase; set together with {@code exportAuthority}
     * @param exportAuthority authority required to export
     */
    public record Security(List<Issuer> issuers, String erasureAuthority, String exportAuthority) {

        public record Issuer(String uri, String tenant) {}
    }

    /**
     * @param keyEncryptionKey 256-bit key encryption key, in Base64, for the local provider
     * @param previousKeyEncryptionKeys former keys, kept readable during a rotation
     */
    public record Local(String keyEncryptionKey, @DefaultValue List<String> previousKeyEncryptionKeys) {

        @Override
        public String toString() {
            return "Local[keyEncryptionKey=***]";
        }
    }
}
