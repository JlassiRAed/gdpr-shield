package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.domain.DataCategory;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("customer")
@DataSubjectId("id")
class Customer {

    // The identifier is assigned by the application: the owner must be known before the save.
    @Id
    final String id;

    @PersonalData(category = DataCategory.EMAIL)
    String email;

    Customer(String id, String email) {
        this.id = id;
        this.email = email;
    }
}
