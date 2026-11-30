package com.cinema.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "spettacoli")
public class Spettacolo {

    @Id
    private Long id;

    private String titolo;

    @Column(name = "posti_totali")
    private int postiTotali;

    private BigDecimal prezzo;

    protected Spettacolo() {
    }

    public Long getId() {
        return id;
    }

    public String getTitolo() {
        return titolo;
    }

    public int getPostiTotali() {
        return postiTotali;
    }

    public BigDecimal getPrezzo() {
        return prezzo;
    }
}
