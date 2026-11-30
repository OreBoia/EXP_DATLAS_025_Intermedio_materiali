package com.palestra.corsi.interno;

import com.palestra.abbonamenti.Abbonamenti;
import org.springframework.stereotype.Service;

@Service
class IscrizioneService {

    private final CorsoArchivio corsi;
    private final Abbonamenti abbonamenti;

    IscrizioneService(CorsoArchivio corsi, Abbonamenti abbonamenti) {
        this.corsi = corsi;
        this.abbonamenti = abbonamenti;
    }

    void iscrivi(String corsoId, String socioId) {
        var corso = corsi.trova(corsoId).orElseThrow(() -> new CorsoNonTrovatoException(corsoId));
        if (!abbonamenti.attivo(socioId)) {
            throw new AbbonamentoNonValidoException(socioId);
        }
        corso.iscrivi(socioId);
    }
}
