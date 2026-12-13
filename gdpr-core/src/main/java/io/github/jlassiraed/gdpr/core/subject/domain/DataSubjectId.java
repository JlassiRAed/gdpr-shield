package io.github.jlassiraed.gdpr.core.subject.domain;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Names the field of a class that holds the identifier of the data owner. Subclasses inherit it. */
@Documented
@Inherited
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface DataSubjectId {

    /** Name of the field holding the owner identifier. */
    String value();

    /** Name of the field holding the tenant of the owner. Empty means the default tenant. */
    String tenant() default "";
}
