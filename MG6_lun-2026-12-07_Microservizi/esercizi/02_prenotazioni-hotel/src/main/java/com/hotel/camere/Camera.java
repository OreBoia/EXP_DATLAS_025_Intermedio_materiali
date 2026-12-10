package com.hotel.camere;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "camere")
public class Camera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String numero;

    @Column(name = "prezzo_notte", nullable = false)
    private int prezzoNotte;

    protected Camera() {
    }

    public Camera(String numero, int prezzoNotte) {
        this.numero = numero;
        this.prezzoNotte = prezzoNotte;
    }

    public Long getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public int getPrezzoNotte() {
        return prezzoNotte;
    }
}
