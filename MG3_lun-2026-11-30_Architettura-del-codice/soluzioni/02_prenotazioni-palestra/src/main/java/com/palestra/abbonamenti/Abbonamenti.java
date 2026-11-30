package com.palestra.abbonamenti;

// API del modulo: l'unica cosa che gli altri moduli possono sapere degli abbonamenti
public interface Abbonamenti {

    boolean attivo(String socioId);
}
