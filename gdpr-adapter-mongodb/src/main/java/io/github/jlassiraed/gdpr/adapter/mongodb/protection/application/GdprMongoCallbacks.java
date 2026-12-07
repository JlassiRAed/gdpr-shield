package io.github.jlassiraed.gdpr.adapter.mongodb.protection.application;

import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;
import java.util.Objects;
import java.util.function.Supplier;
import org.bson.Document;
import org.springframework.data.mongodb.core.convert.MongoConverter;
import org.springframework.data.mongodb.core.mapping.event.AfterConvertCallback;
import org.springframework.data.mongodb.core.mapping.event.BeforeSaveCallback;

/**
 * Encrypts the documents that declare {@code @PersonalData} when they are saved, and decrypts them
 * when they are read. The objects of the application keep their clear values. Register it as a
 * Spring Data entity callback.
 *
 * <p>Like any entity callback, it is not called by update operations ({@code updateFirst},
 * {@code findAndModify}, bulk writes): they would store clear values. Use {@code save}.
 */
public final class GdprMongoCallbacks implements BeforeSaveCallback<Object>, AfterConvertCallback<Object> {

    private final Supplier<? extends DataProtection> gdpr;
    private final Supplier<MongoConverter> converter;

    /** Both are read on first use, as the callbacks are created before the template they serve. */
    public GdprMongoCallbacks(Supplier<? extends DataProtection> gdpr, Supplier<MongoConverter> converter) {
        this.gdpr = Objects.requireNonNull(gdpr);
        this.converter = Objects.requireNonNull(converter);
    }

    @Override
    public Object onBeforeSave(Object entity, Document document, String collection) {
        if (!gdpr.get().hasPersonalData(entity.getClass())) {
            return entity;
        }
        gdpr.get().protect(entity);
        try {
            Document encrypted = new Document();
            converter.get().write(entity, encrypted);
            // The identifier may have been generated into the document only.
            Object id = document.get("_id");
            document.clear();
            document.putAll(encrypted);
            if (id != null) {
                document.put("_id", id);
            }
        } finally {
            gdpr.get().reveal(entity);
        }
        return entity;
    }

    @Override
    public Object onAfterConvert(Object entity, Document document, String collection) {
        return gdpr.get().hasPersonalData(entity.getClass()) ? gdpr.get().reveal(entity) : entity;
    }
}
