package com.palestra.corsi.interno;

class IscrizioneRifiutataException extends RuntimeException {
    IscrizioneRifiutataException(String motivo) {
        super(motivo);
    }
}
