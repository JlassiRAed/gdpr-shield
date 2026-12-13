package io.github.jlassiraed.gdpr.core.audit.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import io.github.jlassiraed.gdpr.core.audit.domain.AuditAction;
import io.github.jlassiraed.gdpr.core.audit.domain.AuditEvent;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompositeAuditSinkTest {

    private final AuditEvent event =
            new AuditEvent(Instant.EPOCH, AuditAction.FORGET, SubjectId.of("1"), "", true);

    @Test
    void recordsInEverySinkInOrder() {
        List<String> received = new ArrayList<>();

        new CompositeAuditSink(List.of(e -> received.add("first"), e -> received.add("second"))).record(event);

        assertThat(received).containsExactly("first", "second");
    }

    @Test
    void dropsEventsWithoutAnySink() {
        assertThatCode(() -> new CompositeAuditSink(List.of()).record(event)).doesNotThrowAnyException();
    }
}
