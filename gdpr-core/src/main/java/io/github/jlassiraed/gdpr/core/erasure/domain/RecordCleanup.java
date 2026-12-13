package io.github.jlassiraed.gdpr.core.erasure.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What to remove from the records of one subject in one stored class. Paths are dotted field
 * names, such as {@code contact.phone}.
 *
 * @param type the stored class
 * @param owner the values of the owner fields of the subject's records, by path
 * @param clear the paths to set to null, or to remove
 * @param held the paths a retention hold keeps: left alone, but checked for remaining values
 */
public record RecordCleanup(Class<?> type, Map<String, Object> owner, List<String> clear, List<String> held) {

    public RecordCleanup {
        Objects.requireNonNull(type);
        owner = Map.copyOf(owner);
        clear = List.copyOf(clear);
        held = List.copyOf(held);
    }
}
