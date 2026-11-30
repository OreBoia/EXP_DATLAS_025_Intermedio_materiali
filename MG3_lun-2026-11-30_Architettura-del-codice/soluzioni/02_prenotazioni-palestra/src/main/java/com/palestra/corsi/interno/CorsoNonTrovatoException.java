package com.palestra.corsi.interno;

class CorsoNonTrovatoException extends RuntimeException {
    CorsoNonTrovatoException(String corsoId) {
        super("corso non trovato: " + corsoId);
    }
}
