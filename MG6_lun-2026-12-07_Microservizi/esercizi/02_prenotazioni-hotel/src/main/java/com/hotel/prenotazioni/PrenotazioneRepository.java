package com.hotel.prenotazioni;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrenotazioneRepository extends JpaRepository<Prenotazione, Long> {

    // Sovrapposizione: una prenotazione esistente che inizia prima della fine e finisce dopo l'inizio
    boolean existsByCameraIdAndArrivoLessThanAndPartenzaGreaterThan(Long cameraId, LocalDate partenza, LocalDate arrivo);
}
