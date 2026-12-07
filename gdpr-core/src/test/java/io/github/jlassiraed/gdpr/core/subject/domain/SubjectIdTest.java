package io.github.jlassiraed.gdpr.core.subject.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class SubjectIdTest {

    @Test
    void usesDefaultTenant() {
        assertThat(SubjectId.of("42").tenant()).isEqualTo(SubjectId.DEFAULT_TENANT);
    }

    @Test
    void sameIdentifierInAnotherTenantIsAnotherSubject() {
        assertThat(SubjectId.of("42").inTenant("acme")).isNotEqualTo(SubjectId.of("42"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void rejectsBlankIdentifierAndTenant(String blank) {
        assertThatIllegalArgumentException().isThrownBy(() -> SubjectId.of(blank));
        assertThatIllegalArgumentException().isThrownBy(() -> SubjectId.of("42").inTenant(blank));
    }

    @Test
    void doesNotExposeIdentifierInText() {
        assertThat(SubjectId.of("jane@example.com").toString()).doesNotContain("jane");
    }
}
