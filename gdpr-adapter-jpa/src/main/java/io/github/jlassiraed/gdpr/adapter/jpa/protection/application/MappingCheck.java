package io.github.jlassiraed.gdpr.adapter.jpa.protection.application;

import io.github.jlassiraed.gdpr.core.protection.domain.InvalidMappingException;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.protection.domain.ProtectNested;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Stream;
import org.hibernate.mapping.Collection;
import org.hibernate.mapping.Component;
import org.hibernate.mapping.PersistentClass;
import org.hibernate.mapping.Property;

/** Refuses the mappings that would silently store personal data in clear. */
final class MappingCheck {

    private MappingCheck() {}

    static void check(PersistentClass entity) {
        entity.getPropertyClosure()
                .forEach(property -> check(entity.getMappedClass(), property));
    }

    private static void check(Class<?> owner, Property property) {
        if (owner == null) {
            return;
        }
        if (property.getValue() instanceof Collection collection) {
            checkCollection(owner, property.getName(), collection);
            return;
        }
        if (property.getValue() instanceof Component component) {
            checkEmbedded(owner, property.getName(), component);
        }
    }

    // Collection rows are written separately, after the entity got its clear values back.
    private static void checkCollection(Class<?> owner, String name, Collection collection) {
        boolean personalElements = collection.getElement() instanceof Component element
                && declaresPersonalData(element.getComponentClass());
        boolean annotatedBasics = !collection.isOneToMany()
                && field(owner, name).isAnnotationPresent(PersonalData.class);
        if (personalElements || annotatedBasics) {
            throw new InvalidMappingException("Personal data in an element collection is not supported: "
                    + owner.getName() + "." + name);
        }
    }

    private static void checkEmbedded(Class<?> owner, String name, Component component) {
        Class<?> embedded = component.getComponentClass();
        if (declaresPersonalData(embedded) && !field(owner, name).isAnnotationPresent(ProtectNested.class)) {
            throw new InvalidMappingException("Add @ProtectNested to " + owner.getName() + "." + name
                    + ": it embeds personal data");
        }
        component.getProperties().forEach(property -> check(embedded, property));
    }

    private static boolean declaresPersonalData(Class<?> type) {
        return type != null && fieldsOf(type)
                .anyMatch(field -> field.isAnnotationPresent(PersonalData.class)
                        || field.isAnnotationPresent(ProtectNested.class));
    }

    private static Field field(Class<?> owner, String name) {
        return fieldsOf(owner)
                .filter(candidate -> candidate.getName().equals(name))
                .findFirst()
                // Annotations are read from fields only: a property-access mapping has none to check.
                .orElseThrow(() -> new InvalidMappingException("No field " + name + " in " + owner.getName()));
    }

    private static Stream<Field> fieldsOf(Class<?> type) {
        return Stream.<Class<?>>iterate(type, Objects::nonNull, Class::getSuperclass)
                .flatMap(declaring -> Arrays.stream(declaring.getDeclaredFields()));
    }
}
