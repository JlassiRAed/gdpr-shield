package io.github.jlassiraed.gdpr.example;

import java.util.Optional;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

// The interceptor of the library encrypts and decrypts: the mapper is an ordinary one.
@Mapper
interface CustomerRepository {

    @Insert("INSERT INTO customer (id, email) VALUES (#{id}, #{email})")
    void insert(Customer customer);

    @Select("SELECT id, email FROM customer WHERE id = #{id}")
    Optional<Customer> findById(String id);

    @Select("SELECT email FROM customer WHERE id = #{id}")
    String storedEmail(String id);
}
