package com.conto;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Conto {

    @Id
    private String numero;
    private String intestatario;
    private BigDecimal saldo;
    private boolean bloccato;

    protected Conto() {
    }

    public Conto(String numero, String intestatario, BigDecimal saldo, boolean bloccato) {
        this.numero = numero;
        this.intestatario = intestatario;
        this.saldo = saldo;
        this.bloccato = bloccato;
    }

    void addebita(BigDecimal importo) {
        if (saldo.compareTo(importo) < 0) {
            throw new SaldoInsufficienteException(numero);
        }
        saldo = saldo.subtract(importo);
    }

    void accredita(BigDecimal importo) {
        if (bloccato) {
            throw new ContoBloccatoException(numero);   // l'accredito fallisce DOPO l'addebito
        }
        saldo = saldo.add(importo);
    }

    public String getNumero() {
        return numero;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }
}
