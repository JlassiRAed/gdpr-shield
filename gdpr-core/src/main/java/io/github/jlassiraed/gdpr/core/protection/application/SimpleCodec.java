package io.github.jlassiraed.gdpr.core.protection.application;

import io.github.jlassiraed.gdpr.core.protection.port.out.ValueCodec;
import java.util.function.Function;

/** A codec made of two functions. */
record SimpleCodec<T>(Class<T> type, Function<T, byte[]> encoder, Function<byte[], T> decoder)
        implements ValueCodec<T> {

    @Override
    public byte[] encode(T value) {
        return encoder.apply(value);
    }

    @Override
    public T decode(byte[] bytes) {
        return decoder.apply(bytes);
    }
}
