package io.github.jlassiraed.gdpr.adapter.json.export.application;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** Leaves the closing of the stream to whoever opened it. */
final class UnclosedStream extends FilterOutputStream {

    UnclosedStream(OutputStream output) {
        super(output);
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        out.write(bytes, offset, length);
    }

    @Override
    public void close() throws IOException {
        flush();
    }
}
