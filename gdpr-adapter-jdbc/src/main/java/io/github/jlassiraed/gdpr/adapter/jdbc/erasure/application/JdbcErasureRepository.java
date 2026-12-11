package io.github.jlassiraed.gdpr.adapter.jdbc.erasure.application;

import io.github.jlassiraed.gdpr.core.StorageException;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;

/** Keeps the erasure records in the table {@code gdpr_erasure}. */
public final class JdbcErasureRepository implements ErasureRepository {

    private static final String UPDATE = "UPDATE gdpr_erasure SET tenant = ?, subject_id = ?, status = ?,"
            + " requested_at = ?, updated_at = ?, attempts = ?, failed_steps = ?,"
            + " purged_at = ? WHERE id = ?";
    private static final String INSERT = "INSERT INTO gdpr_erasure (tenant, subject_id, status,"
            + " requested_at, updated_at, attempts, failed_steps, purged_at, id)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String SELECT_UNFINISHED =
            "SELECT * FROM gdpr_erasure WHERE status <> ? ORDER BY requested_at";
    private static final String SELECT_PURGEABLE = "SELECT * FROM gdpr_erasure WHERE status = ?"
            + " AND purged_at IS NULL AND updated_at <= ? ORDER BY requested_at";
    private static final String STEP_SEPARATOR = "\n";

    private final DataSource dataSource;

    public JdbcErasureRepository(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource);
    }

    @Override
    public void save(ErasureRecord record) {
        // A record has a single writer, so an update followed by an insert cannot race.
        if (write(UPDATE, record) == 0) {
            write(INSERT, record);
        }
    }

    @Override
    public List<ErasureRecord> findUnfinished() {
        return query(SELECT_UNFINISHED, ErasureStatus.COMPLETED.name());
    }

    @Override
    public List<ErasureRecord> findPurgeable(Instant completedBefore) {
        return query(SELECT_PURGEABLE, ErasureStatus.COMPLETED.name(), toTimestamp(completedBefore));
    }

    private int write(String sql, ErasureRecord record) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, record.subjectId().tenant());
                statement.setString(2, record.subjectId().value());
                statement.setString(3, record.status().name());
                statement.setObject(4, toTimestamp(record.requestedAt()));
                statement.setObject(5, toTimestamp(record.updatedAt()));
                statement.setInt(6, record.attempts());
                statement.setString(7, String.join(STEP_SEPARATOR, record.failedSteps()));
                statement.setObject(8, record.purgedAt().map(JdbcErasureRepository::toTimestamp).orElse(null),
                        Types.TIMESTAMP_WITH_TIMEZONE);
                statement.setString(9, record.id().toString());
                return statement.executeUpdate();
            }
        });
    }

    private List<ErasureRecord> query(String sql, Object... parameters) {
        return withConnection(connection -> {
            try (PreparedStatement select = connection.prepareStatement(sql)) {
                for (int i = 0; i < parameters.length; i++) {
                    select.setObject(i + 1, parameters[i]);
                }
                try (ResultSet rows = select.executeQuery()) {
                    List<ErasureRecord> records = new ArrayList<>();
                    while (rows.next()) {
                        records.add(read(rows));
                    }
                    return records;
                }
            }
        });
    }

    private static ErasureRecord read(ResultSet row) throws SQLException {
        String failedSteps = row.getString("failed_steps");
        return new ErasureRecord(
                UUID.fromString(row.getString("id")),
                new SubjectId(row.getString("tenant"), row.getString("subject_id")),
                ErasureStatus.valueOf(row.getString("status")),
                row.getObject("requested_at", OffsetDateTime.class).toInstant(),
                row.getObject("updated_at", OffsetDateTime.class).toInstant(),
                row.getInt("attempts"),
                failedSteps.isEmpty() ? List.of() : Arrays.asList(failedSteps.split(STEP_SEPARATOR)),
                Optional.ofNullable(row.getObject("purged_at", OffsetDateTime.class))
                        .map(OffsetDateTime::toInstant));
    }

    private static OffsetDateTime toTimestamp(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private <T> T withConnection(SqlWork<T> work) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(true);
            return work.apply(connection);
        } catch (SQLException e) {
            // The cause is dropped: database messages often quote the subject identifier.
            throw new StorageException("Cannot access the erasure records: SQL state " + e.getSQLState());
        }
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T apply(Connection connection) throws SQLException;
    }
}
