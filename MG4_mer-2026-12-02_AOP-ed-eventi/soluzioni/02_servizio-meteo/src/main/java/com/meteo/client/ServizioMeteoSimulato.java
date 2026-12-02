package com.meteo.client;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

/** Finto servizio remoto: va in timeout un numero di volte deciso dal test e annota quando viene chiamato. */
@Component
public class ServizioMeteoSimulato {

    private final List<Long> istanti = new ArrayList<>();
    private int fallimentiRimasti;

    public synchronized void reimposta(int fallimenti) {
        fallimentiRimasti = fallimenti;
        istanti.clear();
    }

    public synchronized String previsione(String citta) {
        istanti.add(System.nanoTime());
        if (citta.isBlank()) {
            throw new IllegalArgumentException("città mancante");   // errore che ripetere non risolve
        }
        if (fallimentiRimasti > 0) {
            fallimentiRimasti--;
            throw new TimeoutMeteoException();
        }
        return "Sereno a " + citta;
    }

    public synchronized int chiamate() {
        return istanti.size();
    }

    /** Millisecondi trascorsi tra ogni chiamata e la successiva. */
    public synchronized List<Long> pauseInMillis() {
        var pause = new ArrayList<Long>();
        for (int i = 1; i < istanti.size(); i++) {
            pause.add((istanti.get(i) - istanti.get(i - 1)) / 1_000_000);
        }
        return pause;
    }
}
