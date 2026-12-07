package io.github.jlassiraed.gdpr.core.protection.domain;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field holding an object, collection, array or map whose objects declare personal data.
 * They are protected with the key of the same subject. They must be mutable: records are refused.
 */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ProtectNested {}
