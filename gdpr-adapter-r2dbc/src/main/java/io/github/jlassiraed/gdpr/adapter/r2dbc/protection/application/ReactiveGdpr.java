package io.github.jlassiraed.gdpr.adapter.r2dbc.protection.application;

import io.github.jlassiraed.gdpr.core.erasure.domain.ErasureRecord;
import io.github.jlassiraed.gdpr.core.protection.port.in.Gdpr;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.Objects;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Lets reactive code use the library without blocking its event loop: the work, key storage and KMS
 * calls included, runs on the bounded elastic scheduler. It is not a reactive implementation of the
 * core.
 */
public final class ReactiveGdpr {

    private final Gdpr gdpr;

    public ReactiveGdpr(Gdpr gdpr) {
        this.gdpr = Objects.requireNonNull(gdpr);
    }

    public <T> Mono<T> protect(T entity, SubjectId subjectId) {
        return Mono.fromCallable(() -> gdpr.protect(entity, subjectId))
                .subscribeOn(Schedulers.boundedElastic());
    }

    public <T> Mono<T> reveal(T entity, SubjectId subjectId) {
        return Mono.fromCallable(() -> gdpr.reveal(entity, subjectId))
                .subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<ErasureRecord> forget(SubjectId subjectId) {
        return Mono.fromCallable(() -> gdpr.forget(subjectId))
                .subscribeOn(Schedulers.boundedElastic());
    }
}
