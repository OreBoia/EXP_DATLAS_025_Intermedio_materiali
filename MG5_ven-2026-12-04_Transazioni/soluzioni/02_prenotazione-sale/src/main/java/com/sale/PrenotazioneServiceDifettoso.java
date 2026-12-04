package com.sale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Versione di PARTENZA dell'esercizio, con i tre difetti. Si può consegnare agli studenti
 * rinominandola PrenotazioneService. La versione corretta è {@link PrenotazioneService}.
 */
@Service
public class PrenotazioneServiceDifettoso {

    private final PrenotazioneRepository prenotazioni;
    private final Pagamenti pagamenti;

    PrenotazioneServiceDifettoso(PrenotazioneRepository prenotazioni, Pagamenti pagamenti) {
        this.prenotazioni = prenotazioni;
        this.pagamenti = pagamenti;
    }

    // DIFETTO 1 (self-invocation): questo metodo non è transazionale e chiama prenotaGiorni con this.
    // La chiamata non passa dal proxy: ogni save() fa commit da sola e un errore a metà serie
    // lascia salvate le prenotazioni dei giorni precedenti.
    public void prenotaOgniSettimana(String sala, String cliente, LocalDate primoGiorno, int settimane) {
        List<LocalDate> giorni = IntStream.range(0, settimane)
                .mapToObj(primoGiorno::plusWeeks)
                .toList();
        prenotaGiorni(sala, cliente, giorni);
    }

    @Transactional
    public void prenotaGiorni(String sala, String cliente, List<LocalDate> giorni) {
        giorni.forEach(giorno -> salva(sala, cliente, giorno));
    }

    // DIFETTO 2 (eccezione controllata): CaparraRifiutataException è controllata,
    // quindi la transazione va in commit e la prenotazione resta senza caparra.
    @Transactional
    public Long prenotaConCaparra(String sala, String cliente, LocalDate giorno, BigDecimal caparra)
            throws CaparraRifiutataException {
        var id = salva(sala, cliente, giorno);
        pagamenti.addebitaCaparra(cliente, caparra);
        return id;
    }

    public void sposta(Long prenotazioneId, LocalDate nuovoGiorno) {
        cambiaGiorno(prenotazioneId, nuovoGiorno);
    }

    // DIFETTO 3 (metodo private): il proxy non intercetta i metodi private, quindi non c'è transazione.
    // findById restituisce un oggetto già staccato dal contesto di persistenza:
    // la modifica non viene mai scritta (il dirty checking lavora solo dentro una transazione).
    @Transactional
    private void cambiaGiorno(Long prenotazioneId, LocalDate nuovoGiorno) {
        var prenotazione = prenotazioni.findById(prenotazioneId).orElseThrow();
        if (prenotazioni.existsBySalaAndGiorno(prenotazione.getSala(), nuovoGiorno)) {
            throw new SalaOccupataException(prenotazione.getSala(), nuovoGiorno);
        }
        prenotazione.spostaA(nuovoGiorno);   // nessun save(): "ci pensa il dirty checking"
    }

    private Long salva(String sala, String cliente, LocalDate giorno) {
        if (prenotazioni.existsBySalaAndGiorno(sala, giorno)) {
            throw new SalaOccupataException(sala, giorno);
        }
        return prenotazioni.save(new Prenotazione(sala, cliente, giorno)).getId();
    }
}
