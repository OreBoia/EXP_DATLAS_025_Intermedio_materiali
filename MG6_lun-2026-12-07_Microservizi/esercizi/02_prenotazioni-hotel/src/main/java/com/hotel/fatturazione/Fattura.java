package com.hotel.fatturazione;

import com.hotel.prenotazioni.Prenotazione;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "fatture")
public class Fattura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Chiave esterna verso la tabella "prenotazioni": un'altra tabella condivisa
    @ManyToOne(optional = false)
    @JoinColumn(name = "prenotazione_id")
    private Prenotazione prenotazione;

    private int importo;

    protected Fattura() {
    }

    public Fattura(Prenotazione prenotazione, int importo) {
        this.prenotazione = prenotazione;
        this.importo = importo;
    }

    public Long getId() {
        return id;
    }

    public Prenotazione getPrenotazione() {
        return prenotazione;
    }

    public int getImporto() {
        return importo;
    }
}
