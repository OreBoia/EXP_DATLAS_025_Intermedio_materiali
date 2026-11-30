package com.noleggio.service;

import com.noleggio.modello.TipoBicicletta;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class TariffaService {

    // Si paga ogni ora iniziata, con un minimo di un'ora
    public BigDecimal costo(TipoBicicletta tipo, Instant inizio, Instant fine) {
        long ore = Math.max(1, Duration.between(inizio, fine).plusHours(1).minusNanos(1).toHours());
        var oraria = switch (tipo) {
            case CITTA -> new BigDecimal("2.00");
            case ELETTRICA -> new BigDecimal("5.00");
        };
        return oraria.multiply(BigDecimal.valueOf(ore));
    }
}
