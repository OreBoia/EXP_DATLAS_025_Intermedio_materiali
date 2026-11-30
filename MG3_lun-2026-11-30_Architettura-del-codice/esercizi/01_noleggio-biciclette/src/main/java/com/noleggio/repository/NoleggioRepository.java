package com.noleggio.repository;

import com.noleggio.modello.Noleggio;
import com.noleggio.modello.TipoBicicletta;
import com.noleggio.service.TariffaService;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class NoleggioRepository {

    private final Map<String, Noleggio> noleggi = new ConcurrentHashMap<>();
    private final TariffaService tariffe;

    public NoleggioRepository(TariffaService tariffe) {
        this.tariffe = tariffe;
    }

    public Optional<Noleggio> trova(String id) {
        return Optional.ofNullable(noleggi.get(id));
    }

    public void salva(Noleggio noleggio) {
        noleggi.put(noleggio.id(), noleggio);
    }

    public Noleggio chiudi(Noleggio aperto, TipoBicicletta tipo, Instant fine) {
        var costo = tariffe.costo(tipo, aperto.inizio(), fine);
        var chiuso = new Noleggio(aperto.id(), aperto.biciclettaId(), aperto.cliente(), aperto.inizio(), fine, costo);
        salva(chiuso);
        return chiuso;
    }
}
