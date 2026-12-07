package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.domain.DataCategory;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

// The owner is the Keycloak user: its "sub" claim, within the tenant of the realm.
@Entity
@DataSubjectId(value = "id", tenant = "tenant")
class Profile {

    @Id
    String id;

    String tenant;

    @PersonalData(category = DataCategory.EMAIL)
    @Column(length = 512)
    String email;

    protected Profile() {
    }

    Profile(String id, String tenant, String email) {
        this.id = id;
        this.tenant = tenant;
        this.email = email;
    }
}
