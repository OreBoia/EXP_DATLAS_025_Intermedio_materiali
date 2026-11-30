package com.cinema.dominio;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

// PORTA in uscita
public interface PrenotazioneRepository {

    Optional<Prenotazione> trova(UUID id);

    List<Prenotazione> confermate(Long spettacoloId);

    void salva(Prenotazione prenotazione);
}
