package com.biglietteria;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

/**
 * Il punto d'ingresso per gli acquirenti. Sta FUORI dalla transazione, in un altro bean:
 * ogni tentativo passa dal proxy di AcquistoService, apre una transazione nuova e rilegge la disponibilità.
 */
@Service
public class AcquistoConRetry {

    private final AcquistoService acquisti;

    AcquistoConRetry(AcquistoService acquisti) {
        this.acquisti = acquisti;
    }

    // maxRetries = 3: al massimo 4 tentativi. includes: solo il conflitto, non i biglietti esauriti.
    @Retryable(includes = ObjectOptimisticLockingFailureException.class, maxRetries = 3, delay = 50)
    public Long acquista(Long concertoId, String acquirente) {
        return acquisti.acquista(concertoId, acquirente);
    }
}
