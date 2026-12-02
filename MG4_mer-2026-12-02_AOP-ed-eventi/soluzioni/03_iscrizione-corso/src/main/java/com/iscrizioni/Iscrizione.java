package com.iscrizioni;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Iscrizione {

    @Id
    @GeneratedValue
    private Long id;
    private String email;
    private String corso;

    protected Iscrizione() {
    }

    Iscrizione(String email, String corso) {
        this.email = email;
        this.corso = corso;
    }

    public Long getId() {
        return id;
    }
}
