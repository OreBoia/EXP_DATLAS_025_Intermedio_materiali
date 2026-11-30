package com.cinema.repository;

import com.cinema.dominio.Prenotazione;
import com.cinema.dominio.StatoPrenotazione;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrenotazioneRepository extends JpaRepository<Prenotazione, UUID> {

    List<Prenotazione> findBySpettacoloIdAndStato(Long spettacoloId, StatoPrenotazione stato);
}
