package com.cinema.persistenza;

import com.cinema.dominio.Spettacolo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "spettacoli")
class SpettacoloEntity {

    @Id
    private Long id;

    private String titolo;

    @Column(name = "posti_totali")
    private int postiTotali;

    private BigDecimal prezzo;

    protected SpettacoloEntity() {
    }

    Spettacolo inDominio() {
        return new Spettacolo(id, titolo, postiTotali, prezzo);
    }
}
