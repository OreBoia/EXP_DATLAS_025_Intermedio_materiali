package com.hotel.fatturazione;

import com.hotel.prenotazioni.Prenotazione;
import org.springframework.stereotype.Service;

// Modulo "fatturazione": emette la fattura di una prenotazione
@Service
public class FatturazioneService {

    private final FatturaRepository fatture;

    public FatturazioneService(FatturaRepository fatture) {
        this.fatture = fatture;
    }

    public Fattura emetti(Prenotazione prenotazione) {
        return fatture.save(new Fattura(prenotazione, prenotazione.getTotale()));
    }
}
