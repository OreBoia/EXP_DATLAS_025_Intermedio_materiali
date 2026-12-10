package com.shopflow.inventory;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

// MG5 Avanzato / MG6: il retry sul @Version sta DENTRO il servizio che possiede i dati.
// Ripeterlo da order-service rifarebbe la POST, con il rischio di scaricare due volte.
@Service
class ScaricoConRetry {

    private final ScaricoService scarico;

    ScaricoConRetry(ScaricoService scarico) {
        this.scarico = scarico;
    }

    // Fuori dalla transazione: ogni tentativo apre una transazione NUOVA e rilegge la riga aggiornata
    @Retryable(includes = ObjectOptimisticLockingFailureException.class, maxRetries = 3, delay = 50, jitter = 25)
    public void scarica(String sku, int quantita) {
        scarico.scarica(sku, quantita);
    }
}
