package de.enes.webshop;

import static org.assertj.core.api.Assertions.assertThat;

import de.enes.webshop.order.model.Order;
import de.enes.webshop.order.model.OrderLine;
import de.enes.webshop.order.model.ShippingAddress;
import de.enes.webshop.order.port.OrderRepository;
import de.enes.webshop.shared.Money;
import io.github.microcks.testcontainers.MicrocksContainer;
import io.github.microcks.testcontainers.model.TestRequest;
import io.github.microcks.testcontainers.model.TestResult;
import io.github.microcks.testcontainers.model.TestRunnerType;
import java.io.File;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.Testcontainers;

/**
 * Contract test: Microcks sends the named examples of {@code api/openapi.yaml} to the running
 * application and validates every response against the schema of the contract.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@Sql("/test-data.sql")
class ApiContractTest {

    private static final File CONTRACT = new File("../../api/openapi.yaml");
    private static final String SERVICE = "Webshop Reference API:0.1.0";
    /** All operations with named examples; GET /health has none and is covered by the integration tests. */
    private static final List<String> OPERATIONS = List.of("GET /products", "GET /products/search",
            "GET /products/{id}", "POST /orders", "GET /orders/{id}");
    private static final String MICROCKS_IMAGE = "quay.io/microcks/microcks-uber:1.16.0";

    /** Matches the examples "existing-order" of the contract. */
    private static final UUID EXISTING_ORDER = UUID.fromString("7d1f8a52-3c4e-4b8e-9a61-2f0d5c9e1b47");
    private static final String CUSTOMER = "customer-1";

    private static MicrocksContainer microcks;

    @LocalServerPort
    private int port;

    @Autowired
    private OrderRepository orders;

    @AfterAll
    static void stopMicrocks() {
        if (microcks != null) {
            microcks.stop();
        }
    }

    @Test
    void applicationFulfilsApiContract() throws Exception {
        givenExampleOrderExists();
        // the port is only known after the application has started, so Microcks is started here
        Testcontainers.exposeHostPorts(port);
        microcks = new MicrocksContainer(MICROCKS_IMAGE);
        microcks.start();
        microcks.importAsMainArtifact(CONTRACT);

        TestRequest request = new TestRequest.Builder()
                .serviceId(SERVICE)
                .runnerType(TestRunnerType.OPEN_API_SCHEMA.name())
                .filteredOperations(OPERATIONS)
                .testEndpoint("http://host.testcontainers.internal:" + port)
                .build();
        TestResult result = microcks.testEndpoint(request);

        assertThat(result.isSuccess())
                .as(() -> "Contract violations: " + describe(result))
                .isTrue();
        assertThat(result.getTestCaseResults()).isNotEmpty();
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

    private void givenExampleOrderExists() {
        if (orders.findById(EXISTING_ORDER).isPresent()) {
            return;
        }
        Money price = Money.euros("10.00");
        Order order = Order.pending(EXISTING_ORDER, CUSTOMER,
                List.of(new OrderLine(1, 2, price), new OrderLine(2, 1, price)),
                new ShippingAddress("Erika Mustermann", "Lothstraße 64", "80335", "München", "DE"),
                "existing-order", Instant.parse("2026-12-06T10:00:00Z"));
        orders.save(order.confirm());
    }
}
