package io.github.jlassiraed.gdpr.core.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Keeps the records in a map. The core cannot use the real in-memory one, which is an adapter. */
public final class FakeErasureRepository implements ErasureRepository {

    private final Map<UUID, ErasureRecord> records = new LinkedHashMap<>();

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

    @Override
    public List<ErasureRecord> findPurgeable(Instant completedBefore) {
        return records.values().stream()
                .filter(record -> record.status() == ErasureStatus.COMPLETED)
                .filter(record -> record.purgedAt().isEmpty())
                .filter(record -> !record.updatedAt().isAfter(completedBefore))
                .sorted(Comparator.comparing(ErasureRecord::requestedAt))
                .toList();
    }
}
