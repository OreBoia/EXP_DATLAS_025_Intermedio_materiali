package com.conto;

public class ContoInesistenteException extends RuntimeException {

    public ContoInesistenteException(String numero) {
        super("Il conto " + numero + " non esiste");
    }
}
