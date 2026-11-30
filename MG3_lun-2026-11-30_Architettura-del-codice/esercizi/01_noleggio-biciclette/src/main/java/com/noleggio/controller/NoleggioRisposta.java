package com.noleggio.controller;

import com.noleggio.modello.Noleggio;
import java.math.BigDecimal;

public record NoleggioRisposta(String id, String biciclettaId, String cliente, boolean chiuso, BigDecimal costo) {

    public static NoleggioRisposta da(Noleggio n) {
        return new NoleggioRisposta(n.id(), n.biciclettaId(), n.cliente(), n.chiuso(), n.costo());
    }
}
