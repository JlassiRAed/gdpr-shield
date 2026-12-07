package io.github.jlassiraed.gdpr.core.protection.port.in;

import io.github.jlassiraed.gdpr.core.GdprException;
import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectResolutionException;
import java.util.List;
import java.util.Map;

/**
 * Encrypts and decrypts the personal data of objects. {@code protect} and {@code reveal} modify the
 * given object and return that same instance. If they fail, the object is left unchanged.
 *
 * <p>A field with {@link PersonalData#storedIn()} is moved: {@code protect} sets it to {@code null}
 * and fills the companion field, {@code reveal} does the opposite. Such an object must be protected
 * again before being saved.
 */
public interface DataProtection {

    /**
     * Encrypts the personal data of the object. Data already protected for this subject is kept as is.
     *
     * @throws InvalidMappingException if the class cannot be protected
     * @throws GdprException if the encryption fails or the subject was erased
     */
    <T> T protect(T entity, SubjectId subjectId);

    /**
     * Decrypts the protected data of the object.
     *
     * @throws InvalidMappingException if the class cannot be protected
     * @throws GdprException if the data cannot be decrypted or the subject was erased
     */
    <T> T reveal(T entity, SubjectId subjectId);

    /**
     * Same as {@link #protect(Object, SubjectId)}, for the owner found by the resolver.
     *
     * @throws SubjectResolutionException if no owner can be determined
     */
    <T> T protect(T entity);

    /** Same as {@link #reveal(Object, SubjectId)}, for the owner found by the resolver. */
    <T> T reveal(T entity);

    /**
     * Tells whether the class has something to encrypt: a {@link PersonalData} field that is encrypted,
     * or a {@link ProtectNested} field. Personal data kept in clear does not count.
     */
    boolean hasPersonalData(Class<?> type);

    /**
     * Tells whether no encrypted field of the object, nested ones included, holds a clear value.
     *
     * @throws InvalidMappingException if the class cannot be protected
     */
    boolean isProtected(Object entity);

    /**
     * Checks that the personal data of a class can be protected, without touching any data.
     *
     * @throws InvalidMappingException if it cannot
     */
    void validate(Class<?> type);

    /**
     * The values of the encrypted personal fields of the object, as it currently holds them, nested
     * fields being named {@code outer.inner}. Fields kept in clear are included too.
     */
    Map<String, Object> personalData(Object entity);

    /**
     * The fingerprints to look for in the {@code indexedIn} column to find a value: one per index
     * key, so that data indexed before a key rotation is still found. The value must be written
     * exactly as it was protected.
     *
     * @throws InvalidMappingException if the field is not searchable
     */
    List<String> searchFingerprints(String tenant, Class<?> type, String field, Object value);
}
