package com.shopflow.registry;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Verifica che Spring Cloud e Boot siano compatibili: altrimenti il contesto non parte
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RegistryApplicationTest {

    @Test
    void ilContestoParte() {
    }
}
