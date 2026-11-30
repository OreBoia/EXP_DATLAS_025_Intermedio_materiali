package com.cinema.dominio;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

public record Prenotazione(UUID id, Long spettacoloId, String cliente, Set<Integer> posti,
        StatoPrenotazione stato, BigDecimal totale) {

    public Prenotazione {
        posti = Set.copyOf(posti);
    }

    public Prenotazione annullata() {
        return new Prenotazione(id, spettacoloId, cliente, posti, StatoPrenotazione.ANNULLATA, totale);
    }
}
