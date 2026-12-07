package io.github.jlassiraed.gdpr.core.erasure.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureStatus;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureStep;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class ErasureServiceTest {

    private final AtomicBoolean keyStoreDown = new AtomicBoolean();
    private final AtomicBoolean indexDown = new AtomicBoolean();
    private final ErasureService service = new ErasureService(
            cipher(), new FakeErasureRepository(), List.of(indexStep()));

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
