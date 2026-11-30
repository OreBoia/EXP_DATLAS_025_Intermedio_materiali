package com.palestra.abbonamenti.interno;

import java.time.LocalDate;

public record Abbonamento(String socioId, LocalDate scadenza, boolean sospeso) {
}
