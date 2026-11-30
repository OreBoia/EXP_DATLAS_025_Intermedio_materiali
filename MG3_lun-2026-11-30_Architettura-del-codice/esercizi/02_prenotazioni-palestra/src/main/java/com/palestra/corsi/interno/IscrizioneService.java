package com.palestra.corsi.interno;

import com.palestra.abbonamenti.interno.Abbonamento;
import com.palestra.abbonamenti.interno.AbbonamentoArchivio;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
class IscrizioneService {

    private final CorsoArchivio corsi;
    private final AbbonamentoArchivio abbonamenti;
    private final Clock orologio;

    IscrizioneService(CorsoArchivio corsi, AbbonamentoArchivio abbonamenti, Clock orologio) {
        this.corsi = corsi;
        this.abbonamenti = abbonamenti;
        this.orologio = orologio;
    }

    void iscrivi(String corsoId, String socioId) {
        var corso = corsi.trova(corsoId).orElseThrow(() -> new CorsoNonTrovatoException(corsoId));
        var oggi = LocalDate.now(orologio);
        boolean attivo = abbonamenti.perSocio(socioId)
                .filter(a -> !a.sospeso())
                .map(Abbonamento::scadenza)
                .filter(scadenza -> !scadenza.isBefore(oggi))
                .isPresent();
        if (!attivo) {
            throw new AbbonamentoNonValidoException(socioId);
        }
        corso.iscrivi(socioId);
    }
}
