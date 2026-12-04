package com.sale;

import java.time.LocalDate;

public class SalaOccupataException extends RuntimeException {

    public SalaOccupataException(String sala, LocalDate giorno) {
        super("La sala " + sala + " è già occupata il " + giorno);
    }
}
