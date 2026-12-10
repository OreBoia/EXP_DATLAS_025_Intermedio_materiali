package com.shopflow.semplice;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

// Riga salvata con l'ordine: non ha una tabella sua
@Embeddable
class RigaOrdine {

    private String sku;
    private int quantita;
    private BigDecimal prezzo;                   // prezzo unitario

    protected RigaOrdine() {}

    RigaOrdine(String sku, int quantita, BigDecimal prezzo) {
        this.sku = sku;
        this.quantita = quantita;
        this.prezzo = prezzo;
    }

    BigDecimal subtotale() {
        return prezzo.multiply(BigDecimal.valueOf(quantita));
    }
}
