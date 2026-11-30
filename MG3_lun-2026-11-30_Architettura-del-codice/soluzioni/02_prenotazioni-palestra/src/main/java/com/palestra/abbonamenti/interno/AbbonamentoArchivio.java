package com.palestra.abbonamenti.interno;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

// public solo perché Java lo richiede a chi sta in altri package: non è l'API del modulo
@Repository
public class AbbonamentoArchivio {

    private final Map<String, Abbonamento> abbonamenti = new ConcurrentHashMap<>();

    public AbbonamentoArchivio(Clock orologio) {
        var oggi = LocalDate.now(orologio);
        salva(new Abbonamento("anna", oggi.plusMonths(6), false));
        salva(new Abbonamento("bruno", oggi, false));                    // scade oggi: vale ancora
        salva(new Abbonamento("carla", oggi.minusDays(1), false));       // scaduto
        salva(new Abbonamento("dario", oggi.plusMonths(6), true));       // sospeso
        salva(new Abbonamento("elena", oggi.plusMonths(1), false));
    }

    public Optional<Abbonamento> perSocio(String socioId) {
        return Optional.ofNullable(abbonamenti.get(socioId));
    }

    public void salva(Abbonamento abbonamento) {
        abbonamenti.put(abbonamento.socioId(), abbonamento);
    }
}
