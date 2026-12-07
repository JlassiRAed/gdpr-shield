package io.github.jlassiraed.gdpr.example;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;
import static org.jooq.impl.DSL.unquotedName;

import io.github.jlassiraed.gdpr.adapter.jooq.protection.application.JooqProtection;
import java.util.Optional;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Record2;
import org.jooq.Table;
import org.springframework.stereotype.Repository;

@Repository
class CustomerRepository {

    private static final Table<Record> CUSTOMER = table(unquotedName("customer"));
    private static final Field<String> ID = field(unquotedName("id"), String.class);
    private static final Field<String> EMAIL = field(unquotedName("email"), String.class);

    private final DSLContext jooq;
    private final JooqProtection protection;

    CustomerRepository(DSLContext jooq, JooqProtection protection) {
        this.jooq = jooq;
        this.protection = protection;
    }

    void insert(Customer customer) {
        jooq.insertInto(CUSTOMER)
                .set(protection.write(customer, jooq.newRecord(ID, EMAIL)))
                .execute();
    }

    Optional<Customer> findById(String id) {
        return jooq.select(ID, EMAIL)
                .from(CUSTOMER)
                .where(ID.eq(id))
                .fetchOptional()
                .map(record -> protection.<Record2<String, String>, Customer>reading(Customer.class).map(record));
    }

    String storedEmail(String id) {
        return jooq.select(EMAIL).from(CUSTOMER).where(ID.eq(id)).fetchSingle(EMAIL);
    }
}
