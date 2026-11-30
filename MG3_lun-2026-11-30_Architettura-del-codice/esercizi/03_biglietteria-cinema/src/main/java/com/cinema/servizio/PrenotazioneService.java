package com.cinema.servizio;

import com.cinema.dominio.Prenotazione;
import com.cinema.dominio.StatoPrenotazione;
import com.cinema.repository.PrenotazioneRepository;
import com.cinema.repository.SpettacoloRepository;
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

    private final SpettacoloRepository spettacoli;
    private final PrenotazioneRepository prenotazioni;

    public PrenotazioneService(SpettacoloRepository spettacoli, PrenotazioneRepository prenotazioni) {
        this.spettacoli = spettacoli;
        this.prenotazioni = prenotazioni;
    }

    public Prenotazione prenota(Long spettacoloId, String cliente, List<Integer> posti) {
        var spettacolo = spettacoli.findById(spettacoloId)
                .orElseThrow(() -> new NonTrovatoException("spettacolo " + spettacoloId));

        var richiesti = new LinkedHashSet<>(posti);
        if (richiesti.isEmpty() || richiesti.size() > MASSIMO_POSTI) {
            throw new RichiestaNonValidaException("si prenotano da 1 a " + MASSIMO_POSTI + " posti");
        }
        if (richiesti.stream().anyMatch(p -> p < 1 || p > spettacolo.getPostiTotali())) {
            throw new RichiestaNonValidaException("posto inesistente in sala");
        }
        boolean occupato = prenotazioni.findBySpettacoloIdAndStato(spettacoloId, StatoPrenotazione.CONFERMATA)
                .stream()
                .anyMatch(p -> p.getPosti().stream().anyMatch(richiesti::contains));
        if (occupato) {
            throw new ConflittoException("almeno uno dei posti è già occupato");
        }

        var prenotazione = new Prenotazione();
        prenotazione.setId(UUID.randomUUID());
        prenotazione.setSpettacoloId(spettacoloId);
        prenotazione.setCliente(cliente);
        prenotazione.setPosti(richiesti);
        prenotazione.setStato(StatoPrenotazione.CONFERMATA);
        prenotazione.setTotale(spettacolo.getPrezzo().multiply(BigDecimal.valueOf(richiesti.size())));
        return prenotazioni.save(prenotazione);
    }

    public Prenotazione annulla(UUID id) {
        var prenotazione = trova(id);
        if (prenotazione.getStato() == StatoPrenotazione.ANNULLATA) {
            throw new ConflittoException("la prenotazione è già annullata");
        }
        prenotazione.setStato(StatoPrenotazione.ANNULLATA);
        return prenotazione;
    }

    @Transactional(readOnly = true)
    public Prenotazione trova(UUID id) {
        return prenotazioni.findById(id).orElseThrow(() -> new NonTrovatoException("prenotazione " + id));
    }
}
