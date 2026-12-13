package io.github.jlassiraed.gdpr.core.erasure.port.out;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.erasure.domain.RecordCleanup;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * What every {@link SubjectRecordStore} must do: each implementation extends this test.
 *
 * <p>The record class has the String fields {@code owner}, {@code tenant}, {@code secret} and
 * {@code kept}. The store starts with three records, for the owners and tenants {@code 1/acme},
 * {@code 1/other} and {@code 2/acme}, each holding {@code "s"} in {@code secret} and {@code "k"} in
 * {@code kept}.
 */
public abstract class SubjectRecordStoreContract {

    private SubjectRecordStore store;

    /** Returns a store holding the three records, isolated from the ones of the other tests. */
    protected abstract SubjectRecordStore newStore();

    /** The class of the records. */
    protected abstract Class<?> recordType();

    /** The stored value of one field of one record, read from the store itself. */
    protected abstract String read(String owner, String tenant, String field);

    @BeforeEach
    void createStore() {
        store = newStore();
    }

    @Test
    void listsTheStoredTypes() {
        assertThat(store.storedTypes()).contains(recordType());
    }

    @Test
    void clearsOnlyTheGivenPathsOfTheMatchingRecords() {
        boolean nothingHeld = store.apply(List.of(cleanup(List.of("secret"), List.of())));

        assertThat(nothingHeld).isTrue();
        assertThat(read("1", "acme", "secret")).isNull();
        assertThat(read("1", "acme", "kept")).isEqualTo("k");
        assertThat(read("1", "other", "secret")).as("other tenant").isEqualTo("s");
        assertThat(read("2", "acme", "secret")).as("other owner").isEqualTo("s");
    }

    @Test
    void reportsHeldValuesThatRemain() {
        boolean nothingHeld = store.apply(List.of(cleanup(List.of(), List.of("kept"))));

        assertThat(nothingHeld).isFalse();
        assertThat(read("1", "acme", "kept")).isEqualTo("k");
    }

    @Test
    void reportsNothingHeldOnceTheHeldValuesAreGone() {
        store.apply(List.of(cleanup(List.of("kept"), List.of())));

        assertThat(store.apply(List.of(cleanup(List.of("secret"), List.of("kept"))))).isTrue();
    }

    @Test
    void acceptsNoCleanup() {
        assertThat(store.apply(List.of())).isTrue();
    }

    private RecordCleanup cleanup(List<String> clear, List<String> held) {
        return new RecordCleanup(recordType(), Map.of("owner", "1", "tenant", "acme"), clear, held);
    }
}
