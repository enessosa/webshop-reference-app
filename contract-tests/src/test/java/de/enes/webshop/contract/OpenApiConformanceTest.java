package de.enes.webshop.contract;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.microcks.testcontainers.MicrocksContainer;
import io.github.microcks.testcontainers.model.TestRequest;
import io.github.microcks.testcontainers.model.TestResult;
import io.github.microcks.testcontainers.model.TestRunnerType;
import java.io.File;
import java.net.URI;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.testcontainers.Testcontainers;

/**
 * Microcks sends the named examples of {@code api/openapi.yaml} to the variant under test and
 * validates every response against the schemas of the contract. The example order
 * "existing-order" is part of the seed data.
 */
@EnabledIfEnvironmentVariable(named = "BASE_URL", matches = ".+")
class OpenApiConformanceTest {

    private static final File CONTRACT = new File("../api/openapi.yaml");
    private static final String SERVICE = "Webshop Reference API:0.1.0";
    private static final List<String> OPERATIONS = List.of("GET /products", "GET /products/search",
            "GET /products/{id}", "POST /orders", "GET /orders/{id}");
    private static final String MICROCKS_IMAGE = "quay.io/microcks/microcks-uber:1.16.0";
    private static final Set<String> LOCAL_HOSTS = Set.of("localhost", "127.0.0.1");

    @Test
    void variantFulfilsApiContract() throws Exception {
        try (MicrocksContainer microcks = new MicrocksContainer(MICROCKS_IMAGE)) {
            String endpoint = reachableFromContainer(URI.create(Api.BASE_URL));
            microcks.start();
            microcks.importAsMainArtifact(CONTRACT);

            TestResult result = microcks.testEndpoint(new TestRequest.Builder()
                    .serviceId(SERVICE)
                    .runnerType(TestRunnerType.OPEN_API_SCHEMA.name())
                    .filteredOperations(OPERATIONS)
                    .testEndpoint(endpoint)
                    .build());

            assertThat(result.isSuccess()).as(() -> "Contract violations: " + describe(result)).isTrue();
            assertThat(result.getTestCaseResults()).hasSize(OPERATIONS.size());
        }
    }

    /** Microcks runs in a container: "localhost" there is the container itself, not this machine. */
    private static String reachableFromContainer(final URI baseUrl) {
        if (!LOCAL_HOSTS.contains(baseUrl.getHost())) {
            return baseUrl.toString();
        }
        int port = baseUrl.getPort() == -1 ? 80 : baseUrl.getPort();
        Testcontainers.exposeHostPorts(port);
        return baseUrl.getScheme() + "://host.testcontainers.internal:" + port;
    }

    private static String describe(final TestResult result) {
        return result.getTestCaseResults().stream()
                .filter(testCase -> !testCase.isSuccess())
                .map(testCase -> testCase.getOperationName() + " -> " + testCase.getTestStepResults().stream()
                        .map(step -> step.getRequestName() + ": " + step.getMessage())
                        .toList())
                .toList()
                .toString();
    }
}
