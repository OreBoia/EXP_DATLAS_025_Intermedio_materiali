package com.meteo.client;

public class TimeoutMeteoException extends RuntimeException {

    public TimeoutMeteoException() {
        super("il servizio meteo non ha risposto in tempo");
    }
}
