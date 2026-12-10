package io.github.stickin.oms;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Verifies the modular structure of the application using Spring Modulith.
 * <p>
 * Fails if modules reference each other's internals or otherwise violate the
 * declared module boundaries.
 */
class ModularityTests {

    @Test
    void verifiesModularStructure() {
        ApplicationModules.of(OmsApplication.class).verify();
    }
}
