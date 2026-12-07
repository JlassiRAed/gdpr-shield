package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.domain.DataCategory;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;

@DataSubjectId("id")
public class Customer {

    public String id;

    @PersonalData(category = DataCategory.EMAIL)
    public String email;

    // Used by jOOQ to build the results.
    public Customer() {
    }

    Customer(String id, String email) {
        this.id = id;
        this.email = email;
    }
}
