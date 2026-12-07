package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.export.port.out.PersonalDataSource;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** Tells an export where the data of a customer is. */
@Component
class CustomerDataSource implements PersonalDataSource {

    private final CustomerRepository customers;

    CustomerDataSource(CustomerRepository customers) {
        this.customers = customers;
    }

    @Override
    public String name() {
        return "customers";
    }

    @Override
    public Stream<?> dataOf(SubjectId subjectId) {
        return customers.findById(UUID.fromString(subjectId.value())).stream();
    }
}
