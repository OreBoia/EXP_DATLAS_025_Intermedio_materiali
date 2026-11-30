package com.cinema.persistenza;

import com.cinema.dominio.StatoPrenotazione;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PrenotazioneJpaRepository extends JpaRepository<PrenotazioneEntity, UUID> {

    List<PrenotazioneEntity> findBySpettacoloIdAndStato(Long spettacoloId, StatoPrenotazione stato);
}
