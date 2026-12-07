package io.github.jlassiraed.gdpr.core.retention.domain;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.time.Instant;

/** @param held true if a hold forbids removing it despite its expiry */
public record ExpiredField(SubjectId subjectId, String type, String field, Instant expiredAt, boolean held) {}
