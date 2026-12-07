package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
import java.lang.reflect.Array;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Codecs of arrays and collections. The whole container is encrypted as one value, so its size and
 * content stay hidden. Order and {@code null} elements are kept.
 *
 * <p>Layout: element count, then for each element its length and bytes; a length of -1 is
 * {@code null}.
 */
final class ContainerCodecs {

    private static final int NULL_LENGTH = -1;

    private ContainerCodecs() {}

    @SuppressWarnings("unchecked")
    static ValueCodec<List<Object>> list(ValueCodec<Object> element) {
        return new SimpleCodec<>(
                (Class<List<Object>>) (Class<?>) List.class,
                values -> encodeAll(values, element),
                bytes -> decodeAll(bytes, element).collect(Collectors.toCollection(ArrayList::new)));
    }

    @SuppressWarnings("unchecked")
    static ValueCodec<Set<Object>> set(ValueCodec<Object> element) {
        return new SimpleCodec<>(
                (Class<Set<Object>>) (Class<?>) Set.class,
                values -> encodeAll(values, element),
                bytes -> decodeAll(bytes, element)
                        .collect(Collectors.toCollection(LinkedHashSet::new)));
    }

    @SuppressWarnings("unchecked")
    static ValueCodec<Map<Object, Object>> map(ValueCodec<Object> key, ValueCodec<Object> value) {
        return new SimpleCodec<>(
                (Class<Map<Object, Object>>) (Class<?>) Map.class,
                entries -> encodeEntries(entries, key, value),
                bytes -> decodeEntries(bytes, key, value));
    }

    @SuppressWarnings("unchecked")
    static ValueCodec<Object> array(Class<?> componentType, ValueCodec<Object> element) {
        return new SimpleCodec<>(
                (Class<Object>) componentType.arrayType(),
                values -> encodeAll(Arrays.asList((Object[]) values), element),
                bytes -> decodeAll(bytes, element)
                        .toArray(size -> (Object[]) Array.newInstance(componentType, size)));
    }

    private static byte[] encodeAll(Collection<Object> values, ValueCodec<Object> element) {
        return join(values.stream().map(value -> encodeNullable(value, element)).toList());
    }

    private static Stream<Object> decodeAll(byte[] bytes, ValueCodec<Object> element) {
        return split(bytes).stream().map(part -> decodeNullable(part, element));
    }

    private static byte[] encodeEntries(
            Map<Object, Object> entries, ValueCodec<Object> key, ValueCodec<Object> value) {
        return join(entries.entrySet().stream()
                .flatMap(entry -> Stream.of(
                        encodeNullable(entry.getKey(), key), encodeNullable(entry.getValue(), value)))
                .toList());
    }

    private static Map<Object, Object> decodeEntries(
            byte[] bytes, ValueCodec<Object> key, ValueCodec<Object> value) {
        List<byte[]> parts = split(bytes);
        Map<Object, Object> entries = new LinkedHashMap<>();
        // A loop, because stream collectors reject null values.
        for (int i = 0; i < parts.size(); i += 2) {
            entries.put(decodeNullable(parts.get(i), key), decodeNullable(parts.get(i + 1), value));
        }
        return entries;
    }

    private static byte[] encodeNullable(Object value, ValueCodec<Object> codec) {
        return value == null ? null : codec.encode(value);
    }

    private static Object decodeNullable(byte[] bytes, ValueCodec<Object> codec) {
        return bytes == null ? null : codec.decode(bytes);
    }

    private static byte[] join(List<byte[]> parts) {
        int size = Integer.BYTES + parts.stream()
                .mapToInt(part -> Integer.BYTES + (part == null ? 0 : part.length))
                .sum();
        ByteBuffer buffer = ByteBuffer.allocate(size).putInt(parts.size());
        for (byte[] part : parts) {
            if (part == null) {
                buffer.putInt(NULL_LENGTH);
            } else {
                buffer.putInt(part.length).put(part);
            }
        }
        return buffer.array();
    }

    private static List<byte[]> split(byte[] bytes) {
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        return IntStream.range(0, buffer.getInt())
                .mapToObj(index -> nextPart(buffer))
                .toList();
    }

    private static byte[] nextPart(ByteBuffer buffer) {
        int length = buffer.getInt();
        if (length == NULL_LENGTH) {
            return null;
        }
        byte[] part = new byte[length];
        buffer.get(part);
        return part;
    }
}
