package com.palestra.corsi.interno;

class AbbonamentoNonValidoException extends RuntimeException {
    AbbonamentoNonValidoException(String socioId) {
        super("abbonamento non valido per " + socioId);
    }
}
