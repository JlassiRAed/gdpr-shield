package io.github.jlassiraed.gdpr.adapter.jpa.subject.application;

import io.github.jlassiraed.gdpr.core.subject.domain.SubjectResolutionException;
import io.github.jlassiraed.gdpr.core.subject.port.out.ReferenceAccess;
import java.lang.reflect.Field;
import org.hibernate.Hibernate;
import org.hibernate.proxy.HibernateProxy;
import org.hibernate.proxy.LazyInitializer;

/** Reads lazy references without loading them when only their identifier is needed. */
public final class HibernateReferenceAccess implements ReferenceAccess {

    @Override
    public Object read(Object reference, Field field) {
        if (reference instanceof HibernateProxy proxy && isIdentifier(proxy.getHibernateLazyInitializer(), field)) {
            return proxy.getHibernateLazyInitializer().getInternalIdentifier();
        }
        return valueOf(field, Hibernate.unproxy(reference));
    }

    private static Object valueOf(Field field, Object target) {
        if (!field.trySetAccessible()) {
            throw new SubjectResolutionException("Field " + field.getName() + " is not accessible");
        }
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new SubjectResolutionException("Cannot read field " + field.getName());
        }
    }

    private static boolean isIdentifier(LazyInitializer lazy, Field field) {
        return lazy.isUninitialized()
                && lazy.getSession() != null
                && field.getName().equals(lazy.getSession()
                        .getFactory()
                        .getMappingMetamodel()
                        .getEntityDescriptor(lazy.getEntityName())
                        .getIdentifierPropertyName());
    }
}
