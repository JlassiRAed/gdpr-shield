package io.github.jlassiraed.gdpr.autoconfigure;

import io.github.jlassiraed.gdpr.core.audit.application.CompositeAuditSink;
import io.github.jlassiraed.gdpr.core.audit.port.out.AuditSink;
import io.github.jlassiraed.gdpr.core.erasure.application.ErasedDataPurgeService;
import io.github.jlassiraed.gdpr.core.erasure.domain.PurgeReport;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasedDataPurge;
import io.github.jlassiraed.gdpr.core.erasure.port.out.ErasureRepository;
import java.time.Clock;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronTrigger;

/** Purges the data of erased subjects on a schedule, when {@code gdpr.purge.enabled} is set. */
@AutoConfiguration(after = GdprAutoConfiguration.class)
@ConditionalOnProperty(name = "gdpr.purge.enabled", havingValue = "true")
public class GdprPurgeAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    ErasedDataPurgeService erasedDataPurgeService(
            ErasureRepository records,
            ObjectProvider<ErasedDataPurge> purges,
            ObjectProvider<AuditSink> auditSinks,
            GdprProperties properties) {
        if (purges.stream().findAny().isEmpty()) {
            throw new IllegalStateException(
                    "gdpr.purge.enabled is set but nothing can purge: declare an ErasedDataPurge bean");
        }
        return new ErasedDataPurgeService(
                records,
                purges.orderedStream().toList(),
                new CompositeAuditSink(auditSinks.orderedStream().toList()),
                properties.purge().delay(),
                Clock.systemUTC());
    }

    @Bean
    PurgeSchedule purgeSchedule(ErasedDataPurgeService service, GdprProperties properties) {
        return new PurgeSchedule(service, new CronTrigger(properties.purge().cron()));
    }

    /** Owns its scheduler, so that the application keeps the choice of enabling scheduling. */
    static class PurgeSchedule implements SmartInitializingSingleton, DisposableBean {

        private static final System.Logger LOGGER = System.getLogger(PurgeSchedule.class.getName());

        private final ErasedDataPurgeService service;
        private final CronTrigger trigger;
        private final ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();

        PurgeSchedule(ErasedDataPurgeService service, CronTrigger trigger) {
            this.service = service;
            this.trigger = trigger;
        }

        @Override
        public void afterSingletonsInstantiated() {
            scheduler.setThreadNamePrefix("gdpr-purge-");
            // A batch application must still exit once its work is done.
            scheduler.setDaemon(true);
            scheduler.initialize();
            scheduler.schedule(this::run, trigger);
        }

        @Override
        public void destroy() {
            scheduler.shutdown();
        }

        private void run() {
            PurgeReport report = service.purge();
            LOGGER.log(
                    report.failed().isEmpty() ? System.Logger.Level.INFO : System.Logger.Level.WARNING,
                    "GDPR Shield purge: " + report.purged().size() + " purged, " + report.held().size()
                            + " held, " + report.failed().size() + " failed");
        }
    }
}
