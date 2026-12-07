package io.github.jlassiraed.gdpr.example;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface CustomerRepository extends JpaRepository<Customer, UUID> {

    List<Customer> findByEmailFingerprintIn(List<String> fingerprints);

}
