package io.github.jlassiraed.gdpr.adapter.mybatis.protection.application;

import io.github.jlassiraed.gdpr.core.protection.port.in.DataProtection;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.executor.resultset.ResultSetHandler;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;

/**
 * Encrypts the object given to an insert or update, and decrypts the objects returned by queries.
 *
 * <p>Only a statement whose parameter is the annotated object itself is protected: a statement taking
 * separate values, a map or a list would write them in clear.
 */
@Intercepts({
    @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}),
    @Signature(type = ResultSetHandler.class, method = "handleResultSets", args = {Statement.class})
})
public final class GdprMyBatisInterceptor implements Interceptor {

    private final DataProtection gdpr;

    public GdprMyBatisInterceptor(DataProtection gdpr) {
        this.gdpr = Objects.requireNonNull(gdpr);
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        return invocation.getTarget() instanceof Executor
                ? write(invocation, invocation.getArgs()[1])
                : read(invocation);
    }

    private Object write(Invocation invocation, Object parameter) throws Throwable {
        if (!isProtected(parameter)) {
            return invocation.proceed();
        }
        gdpr.protect(parameter);
        try {
            return invocation.proceed();
        } finally {
            gdpr.reveal(parameter);
        }
    }

    private Object read(Invocation invocation) throws Throwable {
        Object results = invocation.proceed();
        ((List<?>) results).stream()
                .filter(this::isProtected)
                .forEach(gdpr::reveal);
        return results;
    }

    private boolean isProtected(Object value) {
        return value != null && gdpr.hasPersonalData(value.getClass());
    }
}
