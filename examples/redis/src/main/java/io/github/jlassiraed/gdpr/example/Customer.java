package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.domain.DataCategory;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;

@DataSubjectId("id")
class Customer {

    final String id;

    @PersonalData(category = DataCategory.EMAIL)
    String email;

    Customer(String id, String email) {
        this.id = id;
        this.email = email;
    }
}
