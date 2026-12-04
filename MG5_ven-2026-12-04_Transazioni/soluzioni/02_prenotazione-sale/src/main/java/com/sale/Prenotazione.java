package com.sale;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Prenotazione {

    @Id
    @GeneratedValue
    private Long id;
    private String sala;
    private String cliente;
    private LocalDate giorno;

    protected Prenotazione() {
    }

    Prenotazione(String sala, String cliente, LocalDate giorno) {
        this.sala = sala;
        this.cliente = cliente;
        this.giorno = giorno;
    }

    void spostaA(LocalDate nuovoGiorno) {
        this.giorno = nuovoGiorno;
    }

    public Long getId() {
        return id;
    }

    public String getSala() {
        return sala;
    }
}
