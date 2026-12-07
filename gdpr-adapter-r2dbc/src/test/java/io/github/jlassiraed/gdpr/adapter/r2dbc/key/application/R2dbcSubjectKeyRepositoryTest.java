package io.github.jlassiraed.gdpr.adapter.r2dbc.key.application;

import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepositoryContract;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

class R2dbcSubjectKeyRepositoryTest extends SubjectKeyRepositoryContract {

    @Override
    protected SubjectKeyRepository newRepository() {
        ConnectionFactory connections =
                ConnectionFactories.get("r2dbc:h2:mem:///" + UUID.randomUUID() + "?options=DB_CLOSE_DELAY=-1");
        Mono.usingWhen(
                        connections.create(),
                        connection -> Flux.from(connection.createStatement("CREATE TABLE gdpr_subject_key ("
                                        + "tenant VARCHAR(128), subject_id VARCHAR(128), wrapped_key BYTEA,"
                                        + " erased BOOLEAN NOT NULL, PRIMARY KEY (tenant, subject_id))")
                                .execute()).then(),
                        connection -> connection.close())
                .block();
        return new R2dbcSubjectKeyRepository(connections);
    }
}
