package com.biglietteria;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

@Entity
public class Concerto {

    @Id
    @GeneratedValue
    private Long id;
    private String titolo;
    private int bigliettiDisponibili;

    // Hibernate: UPDATE concerto SET ..., versione = versione + 1 WHERE id = ? AND versione = ?
    // Se la riga è cambiata dopo la lettura, l'UPDATE non trova nulla: ObjectOptimisticLockingFailureException.
    // Togliendo questa riga il test sui due thread vende DUE biglietti per un solo posto.
    @Version
    private long versione;

    protected Concerto() {
    }

    public Concerto(String titolo, int bigliettiDisponibili) {
        this.titolo = titolo;
        this.bigliettiDisponibili = bigliettiDisponibili;
    }

    void vendiUno() {
        if (bigliettiDisponibili == 0) {
            throw new BigliettiEsauritiException(titolo);
        }
        bigliettiDisponibili--;
    }

    public Long getId() {
        return id;
    }
}
