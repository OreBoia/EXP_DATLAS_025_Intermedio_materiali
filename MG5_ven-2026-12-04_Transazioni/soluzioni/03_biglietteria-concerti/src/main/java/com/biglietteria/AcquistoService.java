package com.biglietteria;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcquistoService {

    private final ConcertoRepository concerti;
    private final BigliettoRepository biglietti;
    private final Listino listino;

    AcquistoService(ConcertoRepository concerti, BigliettoRepository biglietti, Listino listino) {
        this.concerti = concerti;
        this.biglietti = biglietti;
        this.listino = listino;
    }

    @Transactional
    public Long acquista(Long concertoId, String acquirente) {
        var concerto = concerti.findById(concertoId).orElseThrow();
        concerto.vendiUno();   // può lanciare BigliettiEsauritiException
        var prezzo = listino.prezzo(concertoId, acquirente);
        return biglietti.save(new Biglietto(concertoId, acquirente, prezzo)).getId();
    }   // commit: l'UPDATE del concerto controlla la versione e può lanciare ObjectOptimisticLockingFailureException
}
