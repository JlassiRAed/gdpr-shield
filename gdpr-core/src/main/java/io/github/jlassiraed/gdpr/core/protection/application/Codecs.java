package io.github.jlassiraed.gdpr.core.protection.application;

import static java.nio.charset.StandardCharsets.UTF_8;
import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The codecs available for each field type. */
final class Codecs {

    private static final List<ValueCodec<?>> BUILT_IN = List.of(
            text(String.class, Function.identity()),
            text(char[].class, String::valueOf, String::toCharArray),
            text(Character.class, value -> value.charAt(0)),
            text(Boolean.class, Boolean::valueOf),
            text(UUID.class, UUID::fromString),
            new SimpleCodec<>(byte[].class, byte[]::clone, byte[]::clone),
            text(Byte.class, Byte::valueOf),
            text(Short.class, Short::valueOf),
            text(Integer.class, Integer::valueOf),
            text(Long.class, Long::valueOf),
            text(Float.class, Float::valueOf),
            text(Double.class, Double::valueOf),
            text(BigInteger.class, BigInteger::new),
            text(BigDecimal.class, BigDecimal::new),
            text(LocalDate.class, LocalDate::parse),
            text(LocalTime.class, LocalTime::parse),
            text(LocalDateTime.class, LocalDateTime::parse),
            text(Instant.class, Instant::parse),
            text(OffsetDateTime.class, OffsetDateTime::parse),
            text(ZonedDateTime.class, ZonedDateTime::parse),
            text(Year.class, Year::parse),
            text(YearMonth.class, YearMonth::parse),
            text(MonthDay.class, MonthDay::parse),
            text(Duration.class, Duration::parse),
            text(Period.class, Period::parse),
            text(Date.class,
                    date -> Long.toString(date.getTime()),
                    millis -> new Date(Long.parseLong(millis))));

    private final Map<Class<?>, ValueCodec<?>> byType;

    Codecs(List<ValueCodec<?>> customCodecs) {
        byType = Stream.concat(BUILT_IN.stream(), customCodecs.stream())
                .collect(Collectors.<ValueCodec<?>, Class<?>, ValueCodec<?>>toMap(
                        ValueCodec::type, Function.identity(), (builtIn, custom) -> custom));
    }

    /**
     * Supports registered types, enums, records of supported types, arrays, and {@code List},
     * {@code Set}, {@code Map} of them.
     */
    Optional<ValueCodec<Object>> forType(Type type) {
        return forType(type, Set.of());
    }

    // A record containing itself has no codec: the records being built are tracked to stop there.
    @SuppressWarnings("unchecked") // A codec only receives values of the field type it was chosen for.
    private Optional<ValueCodec<Object>> forType(Type type, Set<Class<?>> enclosing) {
        Optional<? extends ValueCodec<?>> codec = switch (type) {
            case ParameterizedType generic -> forGeneric(generic, enclosing);
            case Class<?> raw -> forClass(raw, enclosing);
            default -> Optional.empty();
        };
        return codec.map(found -> (ValueCodec<Object>) found);
    }

    private Optional<? extends ValueCodec<?>> forClass(Class<?> type, Set<Class<?>> enclosing) {
        ValueCodec<?> registered = byType.get(type);
        if (registered != null) {
            return Optional.of(registered);
        }
        if (type.isEnum()) {
            return Optional.of(enumCodec(type));
        }
        if (type.isArray()) {
            return forType(type.getComponentType(), enclosing)
                    .map(element -> ContainerCodecs.array(type.getComponentType(), element));
        }
        if (type.isRecord() && !enclosing.contains(type)) {
            return forRecord(type, enclosing);
        }
        return Optional.empty();
    }

    private Optional<? extends ValueCodec<?>> forRecord(Class<?> type, Set<Class<?>> enclosing) {
        Set<Class<?>> inner = Stream.concat(enclosing.stream(), Stream.of(type))
                .collect(Collectors.toSet());
        List<ValueCodec<Object>> components = Stream.of(type.getRecordComponents())
                .map(component -> forType(component.getGenericType(), inner))
                .flatMap(Optional::stream)
                .toList();
        return components.size() == type.getRecordComponents().length
                ? Optional.of(ContainerCodecs.record(type, components))
                : Optional.empty();
    }

    private Optional<? extends ValueCodec<?>> forGeneric(ParameterizedType generic, Set<Class<?>> enclosing) {
        Class<?> raw = (Class<?>) generic.getRawType();
        Type[] arguments = generic.getActualTypeArguments();
        if (raw == List.class) {
            return forType(arguments[0], enclosing).map(ContainerCodecs::list);
        }
        if (raw == Set.class) {
            return forType(arguments[0], enclosing).map(ContainerCodecs::set);
        }
        if (raw == Map.class) {
            return forType(arguments[0], enclosing)
                    .flatMap(key -> forType(arguments[1], enclosing)
                            .map(value -> ContainerCodecs.map(key, value)));
        }
        // Generic records are not supported: their component types are not known here.
        return raw.isRecord() ? Optional.empty() : forClass(raw, enclosing);
    }

    private static <T> ValueCodec<T> enumCodec(Class<T> type) {
        Map<String, T> constants = Stream.of(type.getEnumConstants())
                .collect(Collectors.toMap(constant -> ((Enum<?>) constant).name(), Function.identity()));
        // An unknown name gives null, which would silently lose the value.
        return text(type,
                constant -> ((Enum<?>) constant).name(),
                name -> Optional.ofNullable(constants.get(name)).orElseThrow());
    }

    private static <T> ValueCodec<T> text(Class<T> type, Function<String, T> parse) {
        return text(type, Object::toString, parse);
    }

    private static <T> ValueCodec<T> text(
            Class<T> type, Function<T, String> format, Function<String, T> parse) {
        return new SimpleCodec<>(
                type,
                value -> format.apply(value).getBytes(UTF_8),
                bytes -> parse.apply(new String(bytes, UTF_8)));
    }
}
