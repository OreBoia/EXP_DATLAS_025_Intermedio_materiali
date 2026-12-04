package com.conto;

public class SaldoInsufficienteException extends RuntimeException {

    public SaldoInsufficienteException(String numero) {
        super("Saldo insufficiente sul conto " + numero);
    }
}
