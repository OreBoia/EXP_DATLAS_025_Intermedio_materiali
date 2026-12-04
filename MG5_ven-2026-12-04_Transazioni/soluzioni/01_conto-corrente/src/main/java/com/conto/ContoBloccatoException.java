package com.conto;

/** RuntimeException: con @Transactional provoca il rollback senza configurare nulla. */
public class ContoBloccatoException extends RuntimeException {

    public ContoBloccatoException(String numero) {
        super("Il conto " + numero + " è bloccato: accredito rifiutato");
    }
}
