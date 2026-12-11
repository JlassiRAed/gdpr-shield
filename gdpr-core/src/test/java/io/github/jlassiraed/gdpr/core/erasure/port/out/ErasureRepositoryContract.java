package io.github.jlassiraed.gdpr.core.erasure.port.out;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What every {@link ErasureRepository} must do: each implementation extends this test. */
public abstract class ErasureRepositoryContract {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    /** Returns an empty repository, isolated from the ones of the other tests. */
    protected abstract ErasureRepository newRepository();

    @Test
    void keepsTheLatestStateAndListsUnfinishedRecords() {
        ErasureRepository repository = newRepository();
        ErasureRecord record = ErasureRecord.requested(SubjectId.of("1").inTenant("acme"), NOW);
        repository.save(record);
        ErasureRecord partial = record.processing(NOW)
                .finished(ErasureStatus.PARTIALLY_COMPLETED, List.of("index", "files"), NOW);

        repository.save(partial);

        assertThat(repository.findUnfinished()).containsExactly(partial);

        repository.save(partial.finished(ErasureStatus.COMPLETED, List.of(), NOW));

        assertThat(repository.findUnfinished()).isEmpty();
    }

    @Test
    void listsCompletedRecordsUntilTheyArePurged() {
        ErasureRepository repository = newRepository();
        ErasureRecord completed = completed("1", NOW);
        repository.save(completed);
        repository.save(completed("2", NOW.plusSeconds(60)));
        repository.save(ErasureRecord.requested(SubjectId.of("3"), NOW));

        assertThat(repository.findPurgeable(NOW)).containsExactly(completed);

        repository.save(completed.purged(NOW));

        assertThat(repository.findPurgeable(NOW)).isEmpty();
    }

    private static ErasureRecord completed(String subject, Instant at) {
        return ErasureRecord.requested(SubjectId.of(subject), at)
                .processing(at)
                .finished(ErasureStatus.COMPLETED, List.of(), at);
    }
}
