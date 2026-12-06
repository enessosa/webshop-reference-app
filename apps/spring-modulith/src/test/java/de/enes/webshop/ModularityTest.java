package de.enes.webshop;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Verifies that the application modules (product, order, payment, transport)
 * only access each other through their public APIs.
 */
class ModularityTest {

    private final ApplicationModules modules = ApplicationModules.of(WebshopApplication.class);

    @Test
    void verifiesModuleStructure() {
        modules.verify();
    }
}
