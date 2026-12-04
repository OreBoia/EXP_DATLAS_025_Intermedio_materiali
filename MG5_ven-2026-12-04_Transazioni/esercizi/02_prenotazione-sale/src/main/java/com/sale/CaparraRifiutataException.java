package com.sale;

public class CaparraRifiutataException extends Exception {

    public CaparraRifiutataException(String cliente) {
        super("Caparra rifiutata per il cliente " + cliente);
    }
}
