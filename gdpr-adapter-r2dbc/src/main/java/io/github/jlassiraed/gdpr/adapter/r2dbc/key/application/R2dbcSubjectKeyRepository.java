package io.github.jlassiraed.gdpr.adapter.r2dbc.key.application;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.r2dbc.spi.Connection;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.R2dbcException;
import io.r2dbc.spi.Statement;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Stores the keys in the table {@code gdpr_subject_key} through R2DBC. The port of the core is
 * blocking: call it from a thread allowed to block, as {@code ReactiveGdpr} does. Parameters use the
 * {@code $1} syntax of PostgreSQL and H2.
 */
public final class R2dbcSubjectKeyRepository implements SubjectKeyRepository {

    private static final String SELECT =
            "SELECT wrapped_key, erased FROM gdpr_subject_key WHERE tenant = $1 AND subject_id = $2";
    private static final String INSERT_KEY =
            "INSERT INTO gdpr_subject_key (tenant, subject_id, wrapped_key, erased) VALUES ($1, $2, $3, FALSE)";
    private static final String INSERT_TOMBSTONE =
            "INSERT INTO gdpr_subject_key (tenant, subject_id, wrapped_key, erased) VALUES ($1, $2, NULL, TRUE)";
    private static final String ERASE =
            "UPDATE gdpr_subject_key SET wrapped_key = NULL, erased = TRUE WHERE tenant = $1 AND subject_id = $2";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private record Row(Optional<WrappedKey> key, boolean erased) {}

    private final ConnectionFactory connections;

    public R2dbcSubjectKeyRepository(ConnectionFactory connections) {
        this.connections = Objects.requireNonNull(connections);
    }

    @Override
    public Optional<WrappedKey> find(SubjectId subjectId) {
        Optional<Row> row = run(connection -> Flux
                .from(statement(connection, SELECT, subjectId).execute())
                .flatMap(result -> result.map((columns, metadata) -> new Row(
                        Optional.ofNullable(columns.get("wrapped_key", byte[].class)).map(WrappedKey::new),
                        Boolean.TRUE.equals(columns.get("erased", Boolean.class)))))
                .next());
        if (row.map(Row::erased).orElse(false)) {
            throw new SubjectErasedException();
        }
        return row.flatMap(Row::key);
    }

    @Override
    public WrappedKey saveIfAbsent(SubjectId subjectId, WrappedKey candidate) {
        Optional<WrappedKey> existing = find(subjectId);
        if (existing.isPresent()) {
            return existing.get();
        }
        try {
            update(connection -> statement(connection, INSERT_KEY, subjectId)
                    .bind("$3", candidate.bytes()));
            return candidate;
        } catch (KeyManagementException insertFailed) {
            // The primary key arbitrates concurrent callers: the loser reads the winner's key.
            return find(subjectId).orElseThrow(() -> insertFailed);
        }
    }

    @Override
    public void destroy(SubjectId subjectId) {
        if (erase(subjectId)) {
            return;
        }
        try {
            update(connection -> statement(connection, INSERT_TOMBSTONE, subjectId));
        } catch (KeyManagementException insertFailed) {
            // A concurrent call inserted the row in between: it must still be erased.
            if (!erase(subjectId)) {
                throw insertFailed;
            }
        }
    }

    private boolean erase(SubjectId subjectId) {
        return update(connection -> statement(connection, ERASE, subjectId)) > 0;
    }

    private long update(Function<Connection, Statement> prepared) {
        return run(connection -> Flux.from(prepared.apply(connection).execute())
                        .flatMap(result -> result.getRowsUpdated())
                        .reduce(0L, Long::sum))
                .orElse(0L);
    }

    private static Statement statement(Connection connection, String sql, SubjectId subjectId) {
        return connection.createStatement(sql)
                .bind("$1", subjectId.tenant())
                .bind("$2", subjectId.value());
    }

    private <T> Optional<T> run(Function<Connection, Mono<T>> work) {
        try {
            return Mono.usingWhen(connections.create(), work, Connection::close)
                    .blockOptional(TIMEOUT);
        } catch (R2dbcException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new KeyManagementException("Cannot access the subject keys: SQL state " + e.getSqlState(), null);
        }
    }
}
