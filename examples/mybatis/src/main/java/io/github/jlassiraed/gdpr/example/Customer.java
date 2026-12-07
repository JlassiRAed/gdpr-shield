package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.domain.DataCategory;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;

@DataSubjectId("id")
public class Customer {

    String id;

    @PersonalData(category = DataCategory.EMAIL)
    String email;

    // Used by MyBatis to build the results.
    public Customer() {
    }

    Customer(String id, String email) {
        this.id = id;
        this.email = email;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }
}
