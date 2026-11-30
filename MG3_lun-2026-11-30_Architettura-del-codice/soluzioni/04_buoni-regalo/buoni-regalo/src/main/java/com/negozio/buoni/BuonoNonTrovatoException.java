package com.negozio.buoni;

public class BuonoNonTrovatoException extends RuntimeException {
    public BuonoNonTrovatoException(BuonoId id) {
        super("buono non trovato: " + id.valore());
    }
}
