package com.biglietteria;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Biglietto {

    @Id
    @GeneratedValue
    private Long id;
    private Long concertoId;
    private String acquirente;
    private BigDecimal prezzo;

    protected Biglietto() {
    }

    Biglietto(Long concertoId, String acquirente, BigDecimal prezzo) {
        this.concertoId = concertoId;
        this.acquirente = acquirente;
        this.prezzo = prezzo;
    }

    public Long getId() {
        return id;
    }
}
