package io.github.jlassiraed.gdpr.core.erasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jlassiraed.gdpr.core.ManualClock;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class ErasureServiceTest {

    private final AtomicBoolean keyStoreDown = new AtomicBoolean();
    private final AtomicBoolean indexDown = new AtomicBoolean();
    private final ManualClock clock = new ManualClock(Instant.parse("2026-01-01T00:00:00Z"));
    private final List<AuditEvent> events = new ArrayList<>();
    private final ErasureService service = ErasureService.builder(cipher(), new FakeErasureRepository())
            .step(indexStep())
            .auditSink(events::add)
            .clock(clock)
            .build();

    @Test
    void auditsACompletedErasure() {
        ErasureRecord record = service.forget(SubjectId.of("1"));

        assertThat(record.status()).isEqualTo(ErasureStatus.COMPLETED);
        assertThat(events).singleElement().satisfies(event -> {
            assertThat(event.action()).isEqualTo(AuditAction.FORGET);
            assertThat(event.at()).isEqualTo(clock.instant());
            assertThat(event.successful()).isTrue();
        });
    }

    @Test
    void erasesNothingWhenTheAccessPolicyRefuses() {
        FakeErasureRepository records = new FakeErasureRepository();
        ErasureService guarded = ErasureService.builder(cipher(), records)
                .accessPolicy(operation -> {
                    throw new IllegalStateException("denied");
                })
                .build();

        assertThatThrownBy(() -> guarded.forget(SubjectId.of("1"))).hasMessage("denied");
        assertThatThrownBy(guarded::retryErasures).hasMessage("denied");
        assertThat(records.findUnfinished()).isEmpty();
    }

    @Test
    void datesTheRecordWithTheGivenClock() {
        indexDown.set(true);
        ErasureRecord first = service.erase(SubjectId.of("1"));
        clock.advance(Duration.ofHours(1));
        indexDown.set(false);

        ErasureRecord retried = service.retryUnfinished().getFirst();

        assertThat(first.requestedAt()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(retried.requestedAt()).isEqualTo(first.requestedAt());
        assertThat(retried.updatedAt()).isEqualTo(Instant.parse("2026-01-01T01:00:00Z"));
        assertThat(retried.attempts()).isEqualTo(2);
    }

    @Test
    void reportsAFailureToDestroyTheKey() {
        keyStoreDown.set(true);

        ErasureRecord record = service.erase(SubjectId.of("1"));

        assertThat(record.status()).isEqualTo(ErasureStatus.FAILED);
        assertThat(record.failedSteps()).containsExactly("key");
    }

    @Test
    void retriesAPartialErasureUntilItCompletes() {
        indexDown.set(true);
        assertThat(service.erase(SubjectId.of("1")).status()).isEqualTo(ErasureStatus.PARTIALLY_COMPLETED);
        indexDown.set(false);

        assertThat(service.retryUnfinished()).singleElement().satisfies(record -> {
            assertThat(record.status()).isEqualTo(ErasureStatus.COMPLETED);
            assertThat(record.attempts()).isEqualTo(2);
        });
        assertThat(service.retryUnfinished()).isEmpty();
    }

    private ErasureStep indexStep() {
        return new ErasureStep() {
            @Override
            public String name() {
                return "index";
            }

            @Override
            public void erase(SubjectId subjectId) {
                failIf(indexDown);
            }
        };
    }

    private SubjectCipher cipher() {
        return new SubjectCipher() {
            @Override
            public byte[] encrypt(byte[] plaintext, SubjectId subjectId) {
                return plaintext;
            }

            @Override
            public byte[] decrypt(byte[] encrypted, SubjectId subjectId) {
                return encrypted;
            }

            @Override
            public void destroyKey(SubjectId subjectId) {
                failIf(keyStoreDown);
            }
        };
    }

    private static void failIf(AtomicBoolean down) {
        if (down.get()) {
            throw new IllegalStateException("unavailable");
        }
    }
}
