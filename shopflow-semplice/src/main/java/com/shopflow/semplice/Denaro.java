package com.shopflow.semplice;

import java.math.BigDecimal;
import java.util.Currency;

// Stesso JSON di shopflow-microservizi: {"importo": 12.50, "valuta": "EUR"}
record Denaro(BigDecimal importo, Currency valuta) {

    static final Currency EUR = Currency.getInstance("EUR");

    Denaro {
        if (importo == null || valuta == null) throw new IllegalArgumentException("importo e valuta sono obbligatori");
        if (importo.signum() < 0) throw new IllegalArgumentException("importo negativo");
        if (!EUR.equals(valuta)) throw new IllegalArgumentException("in questa versione si accettano solo EUR");
    }
}
