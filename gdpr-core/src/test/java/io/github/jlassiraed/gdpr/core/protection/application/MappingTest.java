package io.github.jlassiraed.gdpr.core.protection.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.github.jlassiraed.gdpr.core.erasure.application.FakeErasureRepository;
import io.github.jlassiraed.gdpr.core.facade.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.facade.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class MappingTest {

    static class Nothing { String name = "x"; }
    static class Primitive { @PersonalData int age; }
    static class Unsupported { @PersonalData Thread thread; }
    static class NoCompanion { @PersonalData Integer age; }
    static class MissingCompanion { @PersonalData(storedIn = "absent") Integer age; }
    static class WrongCompanion { @PersonalData(storedIn = "other") Integer age; Integer other; }
    static class FinalField { @PersonalData final String name = "x"; }
    static class RawList { @SuppressWarnings("rawtypes") @PersonalData(storedIn = "o") List values; String o; }
    static class UnknownElement { @PersonalData(storedIn = "o") List<Object> values; String o; }
    static class PrimitiveArray { @PersonalData(storedIn = "o") int[] data; String o; }
    static class SharedCompanion {
        @PersonalData(storedIn = "encrypted") Integer first;
        @PersonalData(storedIn = "encrypted") Integer second;
        String encrypted;
    }

    static List<Object> invalidObjects() {
        return List.of(new Nothing(), new Primitive(), new Unsupported(), new NoCompanion(),
                new MissingCompanion(), new WrongCompanion(), new FinalField(), new SharedCompanion(),
                new RawList(), new UnknownElement(), new PrimitiveArray(), List.of());
    }

    @ParameterizedTest
    @MethodSource("invalidObjects")
    void rejectsWhatItCannotProtect(Object entity) {
        Gdpr gdpr = DefaultGdpr.builder(new FakeSubjectCipher(), new FakeErasureRepository()).build();

        assertThatThrownBy(() -> gdpr.protect(entity, SubjectId.of("1")))
                .isInstanceOf(InvalidMappingException.class);
    }
}
