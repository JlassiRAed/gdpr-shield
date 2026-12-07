package io.github.jlassiraed.gdpr.core.protection.domain;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** How long the personal data of a field may be kept, as an ISO-8601 period such as {@code P3Y}. */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RetentionPeriod {

    String value();
}
