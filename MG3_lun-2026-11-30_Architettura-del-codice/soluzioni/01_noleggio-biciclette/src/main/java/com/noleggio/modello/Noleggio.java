package com.noleggio.modello;

import java.math.BigDecimal;
import java.time.Instant;

// fine e costo sono null finché la bicicletta non viene restituita
public record Noleggio(String id, String biciclettaId, String cliente, Instant inizio, Instant fine, BigDecimal costo) {

    public boolean chiuso() {
        return fine != null;
    }

    public Noleggio chiusoIl(Instant istante, BigDecimal importo) {
        return new Noleggio(id, biciclettaId, cliente, inizio, istante, importo);
    }
}
