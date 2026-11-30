package com.cinema.servizio;

public class RichiestaNonValidaException extends RuntimeException {
    public RichiestaNonValidaException(String messaggio) {
        super(messaggio);
    }
}
