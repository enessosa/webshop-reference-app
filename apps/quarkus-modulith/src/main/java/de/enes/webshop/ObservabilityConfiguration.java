package de.enes.webshop;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.TimeGauge;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import io.quarkus.vertx.http.HttpServerStart;
import jakarta.enterprise.event.ObservesAsync;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import org.jboss.logging.Logger;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Metrics that the Grafana dashboard expects from every variant.
 *
 * <p>The readiness checks ({@code /health}) are not instrumented: Quarkus leaves its own
 * endpoints out of metrics and traces by default.
 */
@Singleton
class ObservabilityConfiguration {

    static final String HTTP_SERVER_REQUESTS = "http.server.requests";

    /** Buckets for p95/p99 in Grafana, as in the Spring variant; the exact percentiles come from k6. */
    @Produces
    @Singleton
    MeterFilter httpServerHistograms() {
        return new MeterFilter() {
            @Override
            public DistributionStatisticConfig configure(final Meter.Id id, final DistributionStatisticConfig config) {
                if (!HTTP_SERVER_REQUESTS.equals(id.getName())) {
                    return config;
                }
                return DistributionStatisticConfig.builder().percentilesHistogram(true).build().merge(config);
            }
        };
    }

    private static final Logger LOG = Logger.getLogger(ObservabilityConfiguration.class);

    /**
     * Records the time from process start (JVM or native) until the HTTP server accepts requests
     * ({@code webshop.ready.time}), as the Spring variant does.
     */
    void recordReadyTime(@ObservesAsync final HttpServerStart event, final MeterRegistry registry) {
        long ms = Duration.between(ProcessHandle.current().info().startInstant().orElseThrow(),
                Instant.now()).toMillis();
        TimeGauge.builder("webshop.ready.time", () -> ms, TimeUnit.MILLISECONDS)
                .description("Time from process start until the Http server accepts requests")
                .register(registry);
        LOG.infof("READY variant=%s ready_ms=%d", "quarkus-modulith", ms);
    }
}
