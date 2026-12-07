package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.shared.Fields;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/** The objects reachable from one object through its {@code @ProtectNested} fields. */
final class ObjectGraph {

    /** @param path where the object was found, empty for the root, ending with a dot otherwise */
    record Node(String path, Object object) {}

    private final ProtectedClasses classes;

    ObjectGraph(ProtectedClasses classes) {
        this.classes = classes;
    }

    /** The root first. Each object appears once, so that cycles end. */
    List<Node> nodesFrom(Object root) {
        List<Node> nodes = new ArrayList<>();
        visit(new Node("", root), Collections.newSetFromMap(new IdentityHashMap<>()), nodes);
        return nodes;
    }

    private void visit(Node node, Set<Object> visited, List<Node> nodes) {
        if (!visited.add(node.object())) {
            return;
        }
        nodes.add(node);
        for (Field field : classes.mappingOf(node.object().getClass()).nested()) {
            String path = node.path() + field.getName() + ".";
            elements(Fields.read(field, node.object()))
                    .forEach(child -> visit(new Node(path, child), visited, nodes));
        }
    }

    private static Stream<Object> elements(Object value) {
        return switch (value) {
            case null -> Stream.empty();
            case Iterable<?> iterable -> StreamSupport.stream(iterable.spliterator(), false)
                    .flatMap(ObjectGraph::elements);
            case Map<?, ?> map -> map.values().stream().flatMap(ObjectGraph::elements);
            case Object[] array -> Arrays.stream(array).filter(Objects::nonNull).flatMap(ObjectGraph::elements);
            default -> Stream.of(value);
        };
    }
}
