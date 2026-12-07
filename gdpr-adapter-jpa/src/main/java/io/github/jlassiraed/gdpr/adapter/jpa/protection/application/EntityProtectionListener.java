package io.github.jlassiraed.gdpr.adapter.jpa.protection.application;

import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;
import java.util.function.Supplier;
import org.hibernate.engine.spi.EntityEntry;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.event.spi.PostInsertEvent;
import org.hibernate.event.spi.PostInsertEventListener;
import org.hibernate.event.spi.PostLoadEvent;
import org.hibernate.event.spi.PostLoadEventListener;
import org.hibernate.event.spi.PostUpdateEvent;
import org.hibernate.event.spi.PostUpdateEventListener;
import org.hibernate.event.spi.PreInsertEvent;
import org.hibernate.event.spi.PreInsertEventListener;
import org.hibernate.event.spi.PreUpdateEvent;
import org.hibernate.event.spi.PreUpdateEventListener;
import org.hibernate.persister.entity.EntityPersister;

/**
 * Keeps clear values in the entities and encrypted values in the database.
 *
 * <p>The values to write are encrypted in the array Hibernate is about to write, and the entity
 * gets its clear values back. Hibernate's snapshot of the loaded state is then aligned on the clear
 * values, otherwise every protected entity would look modified and be updated at every flush.
 */
final class EntityProtectionListener implements PreInsertEventListener, PreUpdateEventListener,
        PostInsertEventListener, PostUpdateEventListener, PostLoadEventListener {

    private final Supplier<? extends DataProtection> gdpr;

    EntityProtectionListener(Supplier<? extends DataProtection> gdpr) {
        this.gdpr = gdpr;
    }

    @Override
    public boolean onPreInsert(PreInsertEvent event) {
        encryptWrittenValues(event.getEntity(), event.getPersister(), event.getState());
        return false;
    }

    @Override
    public boolean onPreUpdate(PreUpdateEvent event) {
        encryptWrittenValues(event.getEntity(), event.getPersister(), event.getState());
        return false;
    }

    @Override
    public void onPostInsert(PostInsertEvent event) {
        alignSnapshot(event.getEntity(), event.getPersister(), event.getSession());
    }

    @Override
    public void onPostUpdate(PostUpdateEvent event) {
        alignSnapshot(event.getEntity(), event.getPersister(), event.getSession());
    }

    @Override
    public void onPostLoad(PostLoadEvent event) {
        Object entity = event.getEntity();
        if (!gdpr.get().hasPersonalData(entity.getClass())) {
            return;
        }
        gdpr.get().reveal(entity);
        alignSnapshot(entity, event.getPersister(), event.getSession());
    }

    private void encryptWrittenValues(Object entity, EntityPersister persister, Object[] written) {
        if (!gdpr.get().hasPersonalData(entity.getClass())) {
            return;
        }
        gdpr.get().protect(entity);
        try {
            Object[] encrypted = persister.getValues(entity);
            for (int property = 0; property < written.length; property++) {
                // Copied: an embedded object would otherwise turn clear again before being written.
                written[property] = copy(persister, property, encrypted[property]);
            }
        } finally {
            gdpr.get().reveal(entity);
        }
    }

    private static Object copy(EntityPersister persister, int property, Object value) {
        return persister.getPropertyTypes()[property].deepCopy(value, persister.getFactory());
    }

    private void alignSnapshot(Object entity, EntityPersister persister, SharedSessionContractImplementor session) {
        if (!gdpr.get().hasPersonalData(entity.getClass())) {
            return;
        }
        EntityEntry entry = session.getPersistenceContextInternal().getEntry(entity);
        if (entry == null || entry.getLoadedState() == null) {
            return;
        }
        Object[] snapshot = entry.getLoadedState();
        Object[] current = persister.getValues(entity);
        for (int property = 0; property < snapshot.length; property++) {
            // Only the protected properties differ from the snapshot.
            if (!persister.getPropertyTypes()[property].isEqual(snapshot[property], current[property])) {
                snapshot[property] = copy(persister, property, current[property]);
            }
        }
    }
}
