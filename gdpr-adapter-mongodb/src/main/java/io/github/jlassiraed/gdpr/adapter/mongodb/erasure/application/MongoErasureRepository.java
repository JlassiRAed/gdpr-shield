package io.github.jlassiraed.gdpr.adapter.mongodb.erasure.application;

import com.mongodb.MongoException;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.bson.Document;
import org.bson.conversions.Bson;

/** Keeps the erasure records in the collection {@code gdpr_erasure}. Instants keep milliseconds. */
public final class MongoErasureRepository implements ErasureRepository {

    private final MongoCollection<Document> records;

    public MongoErasureRepository(MongoDatabase database) {
        this.records = database.getCollection("gdpr_erasure").withWriteConcern(WriteConcern.MAJORITY);
    }

    @Override
    public void save(ErasureRecord record) {
        Document stored = new Document("_id", record.id().toString())
                .append("tenant", record.subjectId().tenant())
                .append("subject", record.subjectId().value())
                .append("status", record.status().name())
                .append("requestedAt", Date.from(record.requestedAt()))
                .append("updatedAt", Date.from(record.updatedAt()))
                .append("attempts", record.attempts())
                .append("failedSteps", record.failedSteps())
                .append("purgedAt", record.purgedAt().map(Date::from).orElse(null));
        translatingErrors(() -> records.replaceOne(
                Filters.eq("_id", record.id().toString()), stored, new ReplaceOptions().upsert(true)));
    }

    @Override
    public List<ErasureRecord> findUnfinished() {
        return find(Filters.ne("status", ErasureStatus.COMPLETED.name()));
    }

    @Override
    public List<ErasureRecord> findPurgeable(Instant completedBefore) {
        // A null filter also matches the records saved before purges existed.
        return find(Filters.and(
                Filters.eq("status", ErasureStatus.COMPLETED.name()),
                Filters.eq("purgedAt", null),
                Filters.lte("updatedAt", Date.from(completedBefore))));
    }

    private List<ErasureRecord> find(Bson filter) {
        return translatingErrors(() -> records.find(filter)
                .sort(Sorts.ascending("requestedAt"))
                .map(MongoErasureRepository::read)
                .into(new ArrayList<>()));
    }

    private static ErasureRecord read(Document stored) {
        return new ErasureRecord(
                UUID.fromString(stored.getString("_id")),
                new SubjectId(stored.getString("tenant"), stored.getString("subject")),
                ErasureStatus.valueOf(stored.getString("status")),
                stored.getDate("requestedAt").toInstant(),
                stored.getDate("updatedAt").toInstant(),
                stored.getInteger("attempts"),
                stored.getList("failedSteps", String.class),
                Optional.ofNullable(stored.getDate("purgedAt")).map(Date::toInstant));
    }

    private static <T> T translatingErrors(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (MongoException e) {
            throw new StorageException("Cannot access the erasure records: " + e.getClass().getSimpleName());
        }
    }
}
