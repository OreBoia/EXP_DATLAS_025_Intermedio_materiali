package com.meteo.client;

import org.springframework.stereotype.Service;

import com.meteo.riprova.Riprova;

/** Prima versione: retry scritto a mano. */
@Service
public class MeteoClientConAspect {

    private final ServizioMeteoSimulato servizio;

    MeteoClientConAspect(ServizioMeteoSimulato servizio) {
        this.servizio = servizio;
    }

    @Riprova(tentativi = 3, attesaMs = 100, su = TimeoutMeteoException.class)
    public String previsione(String citta) {
        return servizio.previsione(citta);
    }
}
