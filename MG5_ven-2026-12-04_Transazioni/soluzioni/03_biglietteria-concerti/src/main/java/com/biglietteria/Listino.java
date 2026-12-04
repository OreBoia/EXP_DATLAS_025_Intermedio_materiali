package com.biglietteria;

import java.math.BigDecimal;

/**
 * Calcolo del prezzo (sconti, fasce): in un sistema vero può richiedere tempo,
 * ed è proprio in quel momento che un altro acquirente legge la stessa disponibilità.
 * Non ha effetti esterni, quindi si può ripetere senza danni a ogni tentativo.
 */
public interface Listino {

    BigDecimal prezzo(Long concertoId, String acquirente);
}
