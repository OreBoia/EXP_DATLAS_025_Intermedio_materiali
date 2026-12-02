package com.ristorante.prenotazioni;

import org.springframework.stereotype.Service;

import com.ristorante.log.Loggato;

@Service
public class PrenotazioneService {

    @Loggato
    public String prenota(String nome, int coperti) {
        if (coperti <= 0) {
            throw new IllegalArgumentException("i coperti devono essere almeno 1");
        }
        return "Tavolo per " + coperti + " a nome " + nome;
    }

    /** Solo per mostrare il limite: this.prenota(..) non passa dal proxy. */
    public String prenotaDaDentro(String nome, int coperti) {
        return this.prenota(nome, coperti);
    }
}
