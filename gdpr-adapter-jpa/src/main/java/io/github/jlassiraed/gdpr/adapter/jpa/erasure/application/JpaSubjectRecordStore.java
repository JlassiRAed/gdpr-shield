package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import io.github.jlassiraed.gdpr.core.erasure.domain.RecordCleanup;
import io.github.jlassiraed.gdpr.core.erasure.port.out.SubjectRecordStore;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.metamodel.EntityType;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The entities of a persistence unit. Values are set to null by bulk updates, all cleanups of a call
 * in one transaction: a column refusing null makes the whole call fail and change nothing. The
 * persistence unit must be resource-local.
 */
public final class JpaSubjectRecordStore implements SubjectRecordStore {

    private final EntityManagerFactory entityManagerFactory;

    public JpaSubjectRecordStore(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = Objects.requireNonNull(entityManagerFactory);
    }

    @Override
    public Set<Class<?>> storedTypes() {
        return entityManagerFactory.getMetamodel().getEntities().stream()
                .map(EntityType::getJavaType)
                .collect(Collectors.toSet());
    }

    @Override
    public boolean storesInline(Field nested) {
        return nested.getType().isAnnotationPresent(Embeddable.class);
    }

    // JPQL navigates a @ManyToOne path, such as customer.id, in a where clause.
    @Override
    public boolean followsReferences() {
        return true;
    }

    @Override
    public boolean apply(List<RecordCleanup> cleanups) {
        return Transactions.inTransaction(entityManagerFactory, "Cannot clean the records of an erased subject", em ->
                cleanups.stream()
                        .map(cleanup -> apply(em, cleanup))
                        .reduce(true, Boolean::logicalAnd));
    }

    /** @return false if held values remain */
    private static boolean apply(EntityManager em, RecordCleanup cleanup) {
        String entity = em.getMetamodel().entity(cleanup.type()).getName();
        SubjectRows rows = new SubjectRows(em, entity, cleanup.owner());
        if (!cleanup.clear().isEmpty()) {
            rows.setToNull(cleanup.clear());
        }
        return cleanup.held().isEmpty() || !rows.holdAnyValue(cleanup.held());
    }
}
