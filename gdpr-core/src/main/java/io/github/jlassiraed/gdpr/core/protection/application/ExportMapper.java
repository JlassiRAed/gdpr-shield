package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.export.domain.ExportedRecord;
import io.github.jlassiraed.gdpr.core.shared.Fields;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Gathers the clear personal values of an object and of its nested objects. */
final class ExportMapper {

    private final ProtectedClasses classes;
    private final ObjectGraph graph;

    ExportMapper(ProtectedClasses classes, ObjectGraph graph) {
        this.classes = classes;
        this.graph = graph;
    }

    ExportedRecord toRecord(String source, Object entity) {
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
        return new ExportedRecord(source, entity.getClass().getSimpleName(), data);
    }

    private Stream<Field> personalFields(Class<?> type) {
        ProtectedClasses.Mapping mapping = classes.mappingOf(type);
        return Stream.concat(
                mapping.encrypted().stream().map(ProtectedField::source), mapping.clear().stream());
    }
}
