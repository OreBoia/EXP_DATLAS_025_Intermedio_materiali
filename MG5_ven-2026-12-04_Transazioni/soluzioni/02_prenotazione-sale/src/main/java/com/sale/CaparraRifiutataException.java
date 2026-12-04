package com.sale;

/** Eccezione CONTROLLATA: per default @Transactional fa commit quando viene lanciata. */
public class CaparraRifiutataException extends Exception {

    public CaparraRifiutataException(String cliente) {
        super("Caparra rifiutata per il cliente " + cliente);
    }
}
