package com.hotel.prenotazioni;

import java.time.LocalDate;

public record NuovaPrenotazione(Long cameraId, String cliente, LocalDate arrivo, LocalDate partenza) {
}
