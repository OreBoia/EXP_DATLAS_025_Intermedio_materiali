package com.shopflow.ordini.client;

import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

// MG6 Avanzato: lettura = idempotente, si può ripetere. Sta in un bean separato dall'adattatore perché la
// traduzione degli errori deve avvenire FUORI dal retry (che deve vedere le eccezioni HTTP originali)
@Component
class LetturaGiacenza {

    private final InventoryClient client;

    LetturaGiacenza(InventoryClient client) {
        this.client = client;
    }

    @Retryable(
        includes = { ResourceAccessException.class, HttpServerErrorException.ServiceUnavailable.class },
        maxRetries = 2, delay = 200, multiplier = 2)       // 3 tentativi in tutto: attese di 200 e 400 ms
    @ConcurrencyLimit(10)                                  // al massimo 10 chiamate contemporanee
    public InventoryClient.Giacenza leggi(String sku) {
        return client.giacenza(sku);
    }
}
