package com.noleggio.repository;

import com.noleggio.modello.Bicicletta;
import com.noleggio.modello.TipoBicicletta;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

// Archivio in memoria: all'esercizio non serve un database
@Repository
public class BiciclettaRepository {

    private final Map<String, Bicicletta> biciclette = new ConcurrentHashMap<>();

    public BiciclettaRepository() {
        salva(new Bicicletta("B1", TipoBicicletta.CITTA, true));
        salva(new Bicicletta("B2", TipoBicicletta.CITTA, true));
        salva(new Bicicletta("E1", TipoBicicletta.ELETTRICA, true));
        salva(new Bicicletta("E2", TipoBicicletta.ELETTRICA, false));   // in manutenzione
    }

    public List<Bicicletta> tutte() {
        return biciclette.values().stream().sorted(Comparator.comparing(Bicicletta::id)).toList();
    }

    public Optional<Bicicletta> trova(String id) {
        return Optional.ofNullable(biciclette.get(id));
    }

    public void salva(Bicicletta bicicletta) {
        biciclette.put(bicicletta.id(), bicicletta);
    }
}
