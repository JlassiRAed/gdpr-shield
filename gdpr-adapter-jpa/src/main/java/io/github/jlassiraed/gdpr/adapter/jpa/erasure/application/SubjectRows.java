package io.github.jlassiraed.gdpr.adapter.jpa.erasure.application;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The rows of one entity belonging to one subject.
 *
 * @param criteria the values of the owner fields, by path
 */
record SubjectRows(EntityManager em, String entity, Map<String, Object> criteria) {

    void setToNull(List<String> paths) {
        String assignments = paths.stream()
                .map(path -> "e." + path + " = null")
                .collect(Collectors.joining(", "));
        query("update " + entity + " e set " + assignments + " where ", "").executeUpdate();
    }

    boolean holdAnyValue(List<String> paths) {
        String present = paths.stream()
                .map(path -> "e." + path + " is not null")
                .collect(Collectors.joining(" or ", " and (", ")"));
        Query count = query("select count(e) from " + entity + " e where ", present);
        return (Long) count.getSingleResult() > 0;
    }

    private Query query(String start, String end) {
        List<String> owners = List.copyOf(criteria.keySet());
        String conditions = IntStream.range(0, owners.size())
                .mapToObj(i -> "e." + owners.get(i) + " = ?" + (i + 1))
                .collect(Collectors.joining(" and "));
        Query query = em.createQuery(start + conditions + end);
        IntStream.range(0, owners.size())
                .forEach(i -> query.setParameter(i + 1, criteria.get(owners.get(i))));
        return query;
    }
}
