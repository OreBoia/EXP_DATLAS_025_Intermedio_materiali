package com.negozio.buoni;

public class RegolaViolataException extends RuntimeException {
    public RegolaViolataException(String regola) {
        super(regola);
    }
}
