package io.github.jlassiraed.gdpr.core.protection.port.out;

import java.util.List;

/**
 * Computes keyed fingerprints for exact-match search. Its keys must be independent of the data
 * encryption keys.
 */
public interface BlindIndexer {

    /**
     * The same context and value always give the same fingerprints.
     *
     * @param context separates the fields, so that equal values of two fields do not match
     * @return one fingerprint per index key, the one of the current key first
     */
    List<String> fingerprints(String context, byte[] value);
}
