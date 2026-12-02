package com.meteo.client;

import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

/** Seconda versione: retry di Spring Framework 7. */
@Service
public class MeteoClientConRetryable {

    private final ServizioMeteoSimulato servizio;

    MeteoClientConRetryable(ServizioMeteoSimulato servizio) {
        this.servizio = servizio;
    }

    // maxRetries conta le ripetizioni DOPO la prima chiamata: 3 significa 4 chiamate in tutto
    @Retryable(includes = TimeoutMeteoException.class, maxRetries = 3, delay = 100, multiplier = 2)
    public String previsione(String citta) {
        return servizio.previsione(citta);
    }
}
