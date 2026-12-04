package com.sale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrenotazioneService {

    private final PrenotazioneRepository prenotazioni;
    private final Pagamenti pagamenti;

    PrenotazioneService(PrenotazioneRepository prenotazioni, Pagamenti pagamenti) {
        this.prenotazioni = prenotazioni;
        this.pagamenti = pagamenti;
    }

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

    @Transactional
    private void cambiaGiorno(Long prenotazioneId, LocalDate nuovoGiorno) {
        var prenotazione = prenotazioni.findById(prenotazioneId).orElseThrow();
        if (prenotazioni.existsBySalaAndGiorno(prenotazione.getSala(), nuovoGiorno)) {
            throw new SalaOccupataException(prenotazione.getSala(), nuovoGiorno);
        }
        prenotazione.spostaA(nuovoGiorno);
    }

    private Long salva(String sala, String cliente, LocalDate giorno) {
        if (prenotazioni.existsBySalaAndGiorno(sala, giorno)) {
            throw new SalaOccupataException(sala, giorno);
        }
        return prenotazioni.save(new Prenotazione(sala, cliente, giorno)).getId();
    }
}
