package com.noleggio.service;

public class NonTrovatoException extends RuntimeException {
    public NonTrovatoException(String cosa) {
        super("non trovato: " + cosa);
    }
}
