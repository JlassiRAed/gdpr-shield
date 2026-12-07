package io.github.jlassiraed.gdpr.example;

import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

/** Redis has no adapter: the application calls protect and reveal itself. */
@Repository
class CustomerRepository {

    private final StringRedisTemplate redis;
    private final Gdpr gdpr;

    CustomerRepository(StringRedisTemplate redis, Gdpr gdpr) {
        this.redis = redis;
        this.gdpr = gdpr;
    }

    void save(Customer customer) {
        // protect modifies the object it receives, so a copy keeps the caller's one clear.
        Customer encrypted = gdpr.protect(new Customer(customer.id, customer.email));
        redis.opsForValue().set(keyOf(encrypted.id), encrypted.email);
    }

    Optional<Customer> findById(String id) {
        return Optional.ofNullable(storedEmail(id))
                .map(email -> gdpr.reveal(new Customer(id, email)));
    }

    String storedEmail(String id) {
        return redis.opsForValue().get(keyOf(id));
    }

    private static String keyOf(String id) {
        return "customer:" + id + ":email";
    }
}
