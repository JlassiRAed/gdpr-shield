package io.github.jlassiraed.gdpr.core.export.port.in;

import io.github.jlassiraed.gdpr.core.GdprException;
import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.stream.Stream;

/** Gives a subject a copy of their data (right of access and portability). */
public interface SubjectExport {

    /**
     * The personal data of the subject, in clear, from every registered source. The stream is lazy;
     * close it once read.
     *
     * @throws GdprException while reading, if data cannot be decrypted or the subject was erased
     */
    Stream<ExportedRecord> export(SubjectId subjectId);
}
