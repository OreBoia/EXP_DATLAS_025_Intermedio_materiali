package com.sale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Versione corretta: i commenti CORREZIONE spiegano cosa è cambiato rispetto a PrenotazioneServiceDifettoso. */
@Service
public class PrenotazioneService {

    private final PrenotazioneRepository prenotazioni;
    private final Pagamenti pagamenti;

    PrenotazioneService(PrenotazioneRepository prenotazioni, Pagamenti pagamenti) {
        this.prenotazioni = prenotazioni;
        this.pagamenti = pagamenti;
    }

    // CORREZIONE 1: la transazione si apre sul metodo che viene chiamato da fuori (attraverso il proxy).
    // La chiamata interna a prenotaGiorni resta una self-invocation, ma ora gira già dentro la transazione.
    // Alternativa: spostare prenotaGiorni in un altro bean e chiamarlo attraverso il suo proxy.
    @Transactional
    public void prenotaOgniSettimana(String sala, String cliente, LocalDate primoGiorno, int settimane) {
        List<LocalDate> giorni = IntStream.range(0, settimane)
                .mapToObj(primoGiorno::plusWeeks)
                .toList();
        prenotaGiorni(sala, cliente, giorni);
    }

    @Transactional   // serve quando prenotaGiorni viene chiamato da un altro bean
    public void prenotaGiorni(String sala, String cliente, List<LocalDate> giorni) {
        giorni.forEach(giorno -> salva(sala, cliente, giorno));
    }

    // CORREZIONE 2: rollbackFor allinea l'eccezione controllata a quelle non controllate.
    // Il metodo continua a lanciarla: il chiamante deve sapere che la caparra è stata rifiutata.
    @Transactional(rollbackFor = CaparraRifiutataException.class)
    public Long prenotaConCaparra(String sala, String cliente, LocalDate giorno, BigDecimal caparra)
            throws CaparraRifiutataException {
        var id = salva(sala, cliente, giorno);
        pagamenti.addebitaCaparra(cliente, caparra);
        return id;
    }

    // CORREZIONE 3: l'annotazione passa dal metodo private al metodo public, l'unico che il proxy intercetta.
    // Ora findById restituisce un oggetto gestito e la modifica viene scritta al commit.
    @Transactional
    public void sposta(Long prenotazioneId, LocalDate nuovoGiorno) {
        cambiaGiorno(prenotazioneId, nuovoGiorno);
    }

    private void cambiaGiorno(Long prenotazioneId, LocalDate nuovoGiorno) {
        var prenotazione = prenotazioni.findById(prenotazioneId).orElseThrow();
        if (prenotazioni.existsBySalaAndGiorno(prenotazione.getSala(), nuovoGiorno)) {
            throw new SalaOccupataException(prenotazione.getSala(), nuovoGiorno);
        }
        prenotazione.spostaA(nuovoGiorno);   // nessun save(): il dirty checking scrive al commit
    }

    private Long salva(String sala, String cliente, LocalDate giorno) {
        if (prenotazioni.existsBySalaAndGiorno(sala, giorno)) {
            throw new SalaOccupataException(sala, giorno);
        }
        return prenotazioni.save(new Prenotazione(sala, cliente, giorno)).getId();
    }
}
