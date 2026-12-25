package de.enes.webshop;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.TimeGauge;
import io.micrometer.observation.ObservationPredicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.http.server.observation.ServerRequestObservationContext;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Keeps the readiness checks of the platform out of traces and metrics: they run every few
 * seconds and would otherwise mix with the requests of a measurement. Records the time from
 * process start until the HTTP server accepts requests ({@code webshop.ready.time}).
 */
@Configuration(proxyBeanMethods = false)
class ObservabilityConfiguration {

    static final String HEALTH_PATH = "/health";

    private final static Logger LOG = LoggerFactory.getLogger(ObservabilityConfiguration.class);

    @Bean
    ObservationPredicate ignoreHealthChecks() {
        return (name, context) -> !(context instanceof ServerRequestObservationContext request
                && HEALTH_PATH.equals(request.getCarrier().getRequestURI()));
    }

    @EventListener(ApplicationReadyEvent.class)
    void recordReadyTime(ApplicationReadyEvent event) {
        MeterRegistry registry = event.getApplicationContext().getBean(MeterRegistry.class);
        long ms = Duration.between(ProcessHandle.current().info().startInstant().orElseThrow(),
                Instant.now()).toMillis();
        TimeGauge.builder("webshop.ready.time", () -> ms, TimeUnit.MILLISECONDS)
                .description("Time from process start until the Http server accepts requests")
                .register(registry);
        LOG.info("READY variant={} ready_ms={}", "spring-modulith", ms);
    }
}
