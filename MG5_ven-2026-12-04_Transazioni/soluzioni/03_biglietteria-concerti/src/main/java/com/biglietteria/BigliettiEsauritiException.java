package com.biglietteria;

/** Il messaggio chiaro per chi arriva tardi. Non viene ripetuta dal retry: riprovare non cambierebbe l'esito. */
public class BigliettiEsauritiException extends RuntimeException {

    public BigliettiEsauritiException(String titolo) {
        super("Biglietti esauriti per \"" + titolo + "\"");
    }
}
