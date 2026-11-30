package com.cinema.servizio;

public class NonTrovatoException extends RuntimeException {
    public NonTrovatoException(String messaggio) {
        super("non trovato: " + messaggio);
    }
}
