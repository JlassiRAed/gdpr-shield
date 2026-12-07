package io.github.jlassiraed.gdpr.adapter.mybatis.protection.application;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jlassiraed.gdpr.core.key.application.EnvelopeSubjectCipher;
import io.github.jlassiraed.gdpr.core.protection.application.DefaultGdpr;
import io.github.jlassiraed.gdpr.core.protection.domain.PersonalData;
import io.github.jlassiraed.gdpr.core.subject.domain.DataSubjectId;
import io.github.jlassiraed.gdpr.crypto.cipher.application.AesGcmCipherEngine;
import io.github.jlassiraed.gdpr.provider.local.erasure.application.InMemoryErasureRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.InMemorySubjectKeyRepository;
import io.github.jlassiraed.gdpr.provider.local.key.application.LocalKeyManagementProvider;
import java.util.UUID;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

class GdprMyBatisInterceptorTest {

    @DataSubjectId("id")
    public static class Customer {
        public Long id;

        @PersonalData
        public String email;
    }

    public interface Customers {
        @Insert("insert into customer (id, email) values (#{id}, #{email})")
        void insert(Customer customer);

        @Select("select id, email from customer where id = #{id}")
        Customer find(long id);

        @Select("select email from customer where id = #{id}")
        String storedEmail(long id);
    }

    @Test
    void encryptsOnWriteAndDecryptsOnRead() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"
                + ";INIT=CREATE TABLE customer (id BIGINT PRIMARY KEY, email VARCHAR(512))");
        Configuration configuration =
                new Configuration(new Environment("test", new JdbcTransactionFactory(), dataSource));
        configuration.addInterceptor(new GdprMyBatisInterceptor(DefaultGdpr.builder(new EnvelopeSubjectCipher(
                        new AesGcmCipherEngine(),
                        new LocalKeyManagementProvider(new byte[32]),
                        new InMemorySubjectKeyRepository()),
                        new InMemoryErasureRepository())
                .build()));
        configuration.addMapper(Customers.class);
        Customer customer = new Customer();
        customer.id = 1L;
        customer.email = "jane@example.com";

        try (SqlSession session = new SqlSessionFactoryBuilder().build(configuration).openSession(true)) {
            Customers customers = session.getMapper(Customers.class);

            customers.insert(customer);

            assertThat(customer.email).isEqualTo("jane@example.com");
            assertThat(customers.storedEmail(1)).startsWith("gdpr:");
            assertThat(customers.find(1).email).isEqualTo("jane@example.com");
        }
    }
}
