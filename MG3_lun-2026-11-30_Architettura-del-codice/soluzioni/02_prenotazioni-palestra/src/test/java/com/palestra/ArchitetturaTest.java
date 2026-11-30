package com.palestra;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ArchitetturaTest {

    ApplicationModules moduli = ApplicationModules.of(PalestraApplication.class);

    @Test
    void confiniRispettati() {
        moduli.verify();    // fallisce se: cicli tra moduli, accesso a "interno", dipendenze non consentite
    }
}
