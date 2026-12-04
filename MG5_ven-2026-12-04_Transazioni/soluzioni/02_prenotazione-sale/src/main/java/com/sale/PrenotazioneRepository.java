package com.sale;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PrenotazioneRepository extends JpaRepository<Prenotazione, Long> {

    boolean existsBySalaAndGiorno(String sala, LocalDate giorno);
}
