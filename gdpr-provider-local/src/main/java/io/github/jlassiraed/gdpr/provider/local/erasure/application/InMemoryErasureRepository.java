package io.github.jlassiraed.gdpr.provider.local.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps the records in memory, for development and tests: they are lost on restart. */
public final class InMemoryErasureRepository implements ErasureRepository {

    private final Map<UUID, ErasureRecord> records = new ConcurrentHashMap<>();

    @Override
    public void save(ErasureRecord record) {
        records.put(record.id(), record);
    }

    @Override
    public List<ErasureRecord> findUnfinished() {
        return records.values().stream()
                .filter(record -> record.status() != ErasureStatus.COMPLETED)
                .sorted(Comparator.comparing(ErasureRecord::requestedAt))
                .toList();
    }
}
