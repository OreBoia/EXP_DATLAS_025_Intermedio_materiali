package com.cinema.servizio;

import com.cinema.dominio.Prenotazione;
import com.cinema.dominio.PrenotazioneRepository;
import com.cinema.dominio.SpettacoloRepository;
import com.cinema.dominio.StatoPrenotazione;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PrenotazioneService {

    private static final int MASSIMO_POSTI = 6;

    private final SpettacoloRepository spettacoli;          // porte, non Spring Data
    private final PrenotazioneRepository prenotazioni;

    public PrenotazioneService(SpettacoloRepository spettacoli, PrenotazioneRepository prenotazioni) {
        this.spettacoli = spettacoli;
        this.prenotazioni = prenotazioni;
    }

    public Prenotazione prenota(Long spettacoloId, String cliente, List<Integer> posti) {
        var spettacolo = spettacoli.trova(spettacoloId)
                .orElseThrow(() -> new NonTrovatoException("spettacolo " + spettacoloId));

        var richiesti = new LinkedHashSet<>(posti);
        if (richiesti.isEmpty() || richiesti.size() > MASSIMO_POSTI) {
            throw new RichiestaNonValidaException("si prenotano da 1 a " + MASSIMO_POSTI + " posti");
        }
        if (richiesti.stream().anyMatch(p -> p < 1 || p > spettacolo.postiTotali())) {
            throw new RichiestaNonValidaException("posto inesistente in sala");
        }
        boolean occupato = prenotazioni.confermate(spettacoloId).stream()
                .anyMatch(p -> p.posti().stream().anyMatch(richiesti::contains));
        if (occupato) {
            throw new ConflittoException("almeno uno dei posti è già occupato");
        }

        var prenotazione = new Prenotazione(UUID.randomUUID(), spettacoloId, cliente, richiesti,
                StatoPrenotazione.CONFERMATA, spettacolo.prezzo().multiply(BigDecimal.valueOf(richiesti.size())));
        prenotazioni.salva(prenotazione);
        return prenotazione;
    }

    public Prenotazione annulla(UUID id) {
        var prenotazione = trova(id);
        if (prenotazione.stato() == StatoPrenotazione.ANNULLATA) {
            throw new ConflittoException("la prenotazione è già annullata");
        }
        var annullata = prenotazione.annullata();
        prenotazioni.salva(annullata);      // il dominio non è un'entità JPA: senza questa riga non si salva nulla
        return annullata;
    }

    @Transactional(readOnly = true)
    public Prenotazione trova(UUID id) {
        return prenotazioni.trova(id).orElseThrow(() -> new NonTrovatoException("prenotazione " + id));
    }
}
