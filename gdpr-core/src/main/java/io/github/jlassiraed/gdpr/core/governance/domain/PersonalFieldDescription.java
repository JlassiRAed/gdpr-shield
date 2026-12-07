package io.github.jlassiraed.gdpr.core.governance.domain;

import io.github.jlassiraed.gdpr.core.protection.domain.DataCategory;
import java.time.Period;
import java.util.Optional;

/** One declared personal field. */
public record PersonalFieldDescription(
        String type,
        String field,
        DataCategory category,
        String purpose,
        Optional<Period> retention,
        boolean encrypted,
        boolean searchable) {}
