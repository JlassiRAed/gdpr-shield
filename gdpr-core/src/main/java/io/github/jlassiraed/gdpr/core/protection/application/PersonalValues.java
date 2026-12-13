package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.shared.Fields;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Gathers the personal values of an object and of its nested objects, as they currently are. */
final class PersonalValues {

    private final ProtectedClasses classes;
    private final ObjectGraph graph;

    PersonalValues(ProtectedClasses classes, ObjectGraph graph) {
        this.classes = classes;
        this.graph = graph;
    }

    /** @return the values by path, in field order; unmodifiable, and possibly holding nulls */
    Map<String, Object> of(Object entity) {
        // Several objects of one collection share a path: their values are then listed together.
        Map<String, List<Object>> values = new LinkedHashMap<>();
        for (ObjectGraph.Node node : graph.nodesFrom(entity)) {
            personalFields(node.object().getClass()).forEach(field -> values
                    .computeIfAbsent(node.path() + field.getName(), name -> new ArrayList<>())
                    .add(Fields.read(field, node.object())));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        // Not a stream collector: those refuse null values.
        values.forEach((name, found) -> data.put(name, found.size() == 1 ? found.getFirst() : found));
        return Collections.unmodifiableMap(data);
    }

    private Stream<Field> personalFields(Class<?> type) {
        ProtectedClasses.Mapping mapping = classes.mappingOf(type);
        return Stream.concat(
                mapping.encrypted().stream().map(ProtectedField::source), mapping.clear().stream());
    }
}
