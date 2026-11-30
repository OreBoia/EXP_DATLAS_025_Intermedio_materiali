package com.palestra.abbonamenti.interno;

import com.palestra.abbonamenti.Abbonamenti;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

// La regola "abbonamento valido" sta nel modulo che possiede i dati
@Service
class AbbonamentiService implements Abbonamenti {

    private final AbbonamentoArchivio archivio;
    private final Clock orologio;

    AbbonamentiService(AbbonamentoArchivio archivio, Clock orologio) {
        this.archivio = archivio;
        this.orologio = orologio;
    }

    @Override
    public boolean attivo(String socioId) {
        var oggi = LocalDate.now(orologio);
        return archivio.perSocio(socioId)
                .filter(a -> !a.sospeso() && !a.scadenza().isBefore(oggi))
                .isPresent();
    }
}
