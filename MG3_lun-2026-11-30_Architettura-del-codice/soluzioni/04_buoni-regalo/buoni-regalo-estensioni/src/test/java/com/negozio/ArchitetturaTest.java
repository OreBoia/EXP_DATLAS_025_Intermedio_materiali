package com.negozio;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ArchitetturaTest {

    ApplicationModules moduli = ApplicationModules.of(BuoniApplication.class);

    @Test
    void confiniRispettati() {
        moduli.verify();
    }
}
