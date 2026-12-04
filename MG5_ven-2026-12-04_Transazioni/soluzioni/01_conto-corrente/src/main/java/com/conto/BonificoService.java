package com.conto;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BonificoService {

    private final ContoRepository conti;

    BonificoService(ContoRepository conti) {
        this.conti = conti;
    }

    @Transactional   // addebito e accredito: tutto o niente
    public void esegui(String da, String a, BigDecimal importo) {
        var origine = trova(da);
        origine.addebita(importo);
        // Dentro la transazione questo save() non serve (dirty checking). È qui per rendere visibile
        // l'effetto della transazione: togliendo @Transactional l'addebito viene confermato subito
        // e il test sul rollback fallisce.
        conti.save(origine);

        var destinazione = trova(a);   // può lanciare ContoInesistenteException
        destinazione.accredita(importo);   // può lanciare ContoBloccatoException
        conti.save(destinazione);
    }

    private Conto trova(String numero) {
        return conti.findById(numero).orElseThrow(() -> new ContoInesistenteException(numero));
    }
}
