package io.github.jlassiraed.gdpr.core.protection.application;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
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
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class CodecsTest {

    enum Color { GREEN }

    static final class Iban {
        private final String number;

        Iban(String number) {
            this.number = number;
        }

        String number() {
            return number;
        }
    }

    private final Codecs codecs = new Codecs(List.of());

    static List<Object> values() {
        LocalDateTime moment = LocalDateTime.of(2000, 2, 29, 13, 45, 30, 123);
        return List.of("Zoé 😀", "secret".toCharArray(), 'é', true, UUID.randomUUID(), Color.GREEN,
                (byte) -1, (short) 2, 3, 4L, 1.5f, 0.1, BigInteger.TEN.pow(40),
                new BigDecimal("1200.500"), LocalDate.of(2000, 2, 29), LocalTime.NOON, moment,
                Instant.ofEpochSecond(1, 2), OffsetDateTime.of(moment, ZoneOffset.ofHours(2)),
                ZonedDateTime.of(moment, ZoneId.of("Europe/Paris")), Year.of(1990),
                YearMonth.of(1990, 5), MonthDay.of(2, 29), Duration.ofMillis(-1500),
                Period.of(1, 2, 3), new Date(-1000));
    }

    @ParameterizedTest
    @MethodSource("values")
    void givesBackAnEqualValue(Object value) {
        ValueCodec<Object> codec = codecs.forType(value.getClass()).orElseThrow();

        assertThat(codec.decode(codec.encode(value))).isEqualTo(value);
    }

    @Test
    void acceptsCustomTypes() {
        ValueCodec<Iban> ibanCodec = new ValueCodec<>() {
            public Class<Iban> type() { return Iban.class; }
            public byte[] encode(Iban iban) { return iban.number().getBytes(UTF_8); }
            public Iban decode(byte[] bytes) { return new Iban(new String(bytes, UTF_8)); }
        };

        assertThat(new Codecs(List.of(ibanCodec)).forType(Iban.class)).isPresent();
        assertThat(codecs.forType(Iban.class)).isEmpty();
    }
}
