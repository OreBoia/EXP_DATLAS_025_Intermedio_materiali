package com.shopflow.ordini.spi;

// MG6: il magazzino non risponde (rete, timeout, 5xx, nessuna istanza). Non controllata: fa rollback
public class MagazzinoNonDisponibileException extends RuntimeException {

    public MagazzinoNonDisponibileException(Throwable causa) {
        super("magazzino non disponibile, riprovare più tardi", causa);
    }
}
