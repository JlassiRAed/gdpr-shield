package io.github.jlassiraed.gdpr.core.protection.domain;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a field holding personal data. It is encrypted unless {@link #encrypted()} says otherwise. */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface PersonalData {

    DataCategory category() default DataCategory.CUSTOM;

    /** Why the data is processed. Documentation only, reported by the inventory. */
    String purpose() default "";

    /** False for data that is exported, retained and inventoried but kept in clear. */
    boolean encrypted() default true;

    /**
     * Name of the {@code String} field receiving the encrypted value, required when the annotated
     * field is not a {@code String}. Empty means the field is encrypted in place.
     */
    String storedIn() default "";

    /**
     * Name of the {@code String} field receiving a keyed fingerprint of the value, which allows
     * exact-match searches. Empty means the field cannot be searched. A fingerprint reveals which
     * records hold the same value, and is not removed by erasure.
     */
    String indexedIn() default "";

    /** Pads the value to a multiple of this many bytes, to hide its length. Zero disables padding. */
    int paddedTo() default 0;
}
