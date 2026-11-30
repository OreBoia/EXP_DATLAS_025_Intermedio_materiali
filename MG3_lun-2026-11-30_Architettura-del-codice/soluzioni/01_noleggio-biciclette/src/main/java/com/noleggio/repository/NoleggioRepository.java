package com.noleggio.repository;

import com.noleggio.modello.Noleggio;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class NoleggioRepository {

    private final Map<String, Noleggio> noleggi = new ConcurrentHashMap<>();

    public Optional<Noleggio> trova(String id) {
        return Optional.ofNullable(noleggi.get(id));
    }

    public void salva(Noleggio noleggio) {
        noleggi.put(noleggio.id(), noleggio);
    }
}
