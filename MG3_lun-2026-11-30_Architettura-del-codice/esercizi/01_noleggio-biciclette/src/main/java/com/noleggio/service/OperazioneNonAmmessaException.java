package com.noleggio.service;

public class OperazioneNonAmmessaException extends RuntimeException {
    public OperazioneNonAmmessaException(String motivo) {
        super(motivo);
    }
}
