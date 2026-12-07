package io.github.jlassiraed.gdpr.adapter.mongodb.key.application;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.RotatableKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.Binary;

/**
 * Stores one document per subject in the collection {@code gdpr_subject_key}. Writes wait for the
 * majority of the replica set, so that a failover cannot bring an erased key back.
 */
public final class MongoSubjectKeyRepository implements RotatableKeyRepository {

    private static final String COLLECTION = "gdpr_subject_key";
    private static final String WRAPPED_KEY = "wrappedKey";
    private static final String ERASED = "erased";

    private final MongoCollection<Document> keys;

    public MongoSubjectKeyRepository(MongoDatabase database) {
        this.keys = database.getCollection(COLLECTION).withWriteConcern(WriteConcern.MAJORITY);
    }

    @Override
    public Optional<WrappedKey> find(SubjectId subjectId) {
        Document stored = translatingErrors(() -> keys.find(byId(subjectId)).first());
        if (stored == null) {
            return Optional.empty();
        }
        if (stored.getBoolean(ERASED)) {
            throw new SubjectErasedException();
        }
        return Optional.of(new WrappedKey(stored.get(WRAPPED_KEY, Binary.class).getData()));
    }

    @Override
    public WrappedKey saveIfAbsent(SubjectId subjectId, WrappedKey candidate) {
        Optional<WrappedKey> existing = find(subjectId);
        if (existing.isPresent()) {
            return existing.get();
        }
        Document created = new Document("_id", idOf(subjectId))
                .append(WRAPPED_KEY, new Binary(candidate.bytes()))
                .append(ERASED, false);
        return translatingErrors(() -> {
            try {
                keys.insertOne(created);
                return candidate;
            } catch (MongoWriteException e) {
                if (e.getError().getCategory() != ErrorCategory.DUPLICATE_KEY) {
                    throw e;
                }
                // A concurrent caller won: its key is the one to use.
                return find(subjectId).orElseThrow(() -> e);
            }
        });
    }

    @Override
    public void destroy(SubjectId subjectId) {
        Bson erasure = Updates.combine(Updates.set(ERASED, true), Updates.unset(WRAPPED_KEY));
        UpdateOptions createTombstone = new UpdateOptions().upsert(true);
        translatingErrors(() -> {
            try {
                return keys.updateOne(byId(subjectId), erasure, createTombstone);
            } catch (MongoWriteException concurrentInsert) {
                return keys.updateOne(byId(subjectId), erasure, createTombstone);
            }
        });
    }

    @Override
    public List<SubjectId> findSubjectsWithKey(Optional<SubjectId> after, int limit) {
        Bson hasKey = Filters.eq(ERASED, false);
        Bson filter = after.map(last -> Filters.and(hasKey, following(last))).orElse(hasKey);
        return translatingErrors(() -> keys.find(filter)
                .sort(Sorts.ascending("_id.tenant", "_id.subject"))
                .limit(limit)
                .map(MongoSubjectKeyRepository::subjectOf)
                .into(new ArrayList<>()));
    }

    @Override
    public boolean replace(SubjectId subjectId, WrappedKey expected, WrappedKey replacement) {
        Bson unchanged = Filters.and(byId(subjectId), Filters.eq(WRAPPED_KEY, new Binary(expected.bytes())));
        Bson change = Updates.set(WRAPPED_KEY, new Binary(replacement.bytes()));
        return translatingErrors(() -> keys.updateOne(unchanged, change).getMatchedCount() > 0);
    }

    private static Bson following(SubjectId subject) {
        return Filters.or(
                Filters.gt("_id.tenant", subject.tenant()),
                Filters.and(Filters.eq("_id.tenant", subject.tenant()), Filters.gt("_id.subject", subject.value())));
    }

    private static SubjectId subjectOf(Document stored) {
        Document id = stored.get("_id", Document.class);
        return new SubjectId(id.getString("tenant"), id.getString("subject"));
    }

    private static Bson byId(SubjectId subjectId) {
        return Filters.eq("_id", idOf(subjectId));
    }

    private static Document idOf(SubjectId subjectId) {
        return new Document("tenant", subjectId.tenant()).append("subject", subjectId.value());
    }

    private static <T> T translatingErrors(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (MongoException e) {
            // The cause is dropped: server messages often quote the subject identifier.
            throw new KeyManagementException(
                    "Cannot access the subject keys: " + e.getClass().getSimpleName(), null);
        }
    }
}
