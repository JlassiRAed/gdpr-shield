package io.github.jlassiraed.gdpr.core.export.port.out;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.stream.Stream;

/**
 * Provides the objects holding data of a subject, related ones included. An export only contains
 * what the registered sources return. Return objects that nothing else is using: they are decrypted.
 */
public interface PersonalDataSource {

    String name();

    Stream<?> dataOf(SubjectId subjectId);
}
