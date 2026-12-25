package de.enes.webshop;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.observation.ObservationPredicate;
import org.junit.jupiter.api.Test;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ObservabilityConfigurationTest {

    private final ObservationPredicate predicate = new ObservabilityConfiguration().ignoreHealthChecks();

    @Test
    void healthChecksAreNotObserved() {
        assertThat(predicate.test("http.server.requests", context("/health"))).isFalse();
    }

    @Test
    void apiRequestsAreObserved() {
        assertThat(predicate.test("http.server.requests", context("/products"))).isTrue();
    }

    private static ServerRequestObservationContext context(final String path) {
        return new ServerRequestObservationContext(new MockHttpServletRequest("GET", path),
                new MockHttpServletResponse());
    }
}
