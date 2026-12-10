package com.shopflow.inventory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// MG6: il caso d'uso del magazzino resta, la porta ScaricoMagazzino no (appartiene a order-service).
// La transazione ora copre SOLO il database inventory
@Service
class ScaricoService {

    private static final Logger log = LoggerFactory.getLogger(ScaricoService.class);

    private final ArticoloJpaRepository articoli;

    ScaricoService(ArticoloJpaRepository articoli) {
        this.articoli = articoli;
    }

    @Transactional
    public void scarica(String sku, int quantita) {
        var articolo = articoli.findById(sku)
                .orElseThrow(() -> new ArticoloSconosciutoException(sku));
        articolo.scarica(quantita);               // nessun save(): il dirty checking scrive al commit
        log.info("Scarico eseguito: sku={} quantita={}", sku, quantita);
    }   // se un'altra transazione ha già modificato la riga: ObjectOptimisticLockingFailureException
}
