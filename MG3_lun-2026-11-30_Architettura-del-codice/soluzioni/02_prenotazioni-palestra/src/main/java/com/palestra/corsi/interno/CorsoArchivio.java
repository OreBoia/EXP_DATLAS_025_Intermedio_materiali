package com.palestra.corsi.interno;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
class CorsoArchivio {

    private final Map<String, Corso> corsi = new ConcurrentHashMap<>();

    CorsoArchivio() {
        aggiungi(new Corso("pilates", "Pilates", 10));
        aggiungi(new Corso("yoga", "Yoga", 1));
    }

    List<Corso> tutti() {
        return corsi.values().stream().sorted(Comparator.comparing(Corso::id)).toList();
    }

    Optional<Corso> trova(String id) {
        return Optional.ofNullable(corsi.get(id));
    }

    private void aggiungi(Corso corso) {
        corsi.put(corso.id(), corso);
    }
}
