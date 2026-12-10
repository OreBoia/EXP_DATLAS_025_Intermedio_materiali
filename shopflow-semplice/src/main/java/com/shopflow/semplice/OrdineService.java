package com.shopflow.semplice;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Il caso d'uso "crea ordine". Tutto in una sola transazione: se una riga non ha giacenza,
// le righe già scaricate tornano indietro e l'ordine non viene salvato
@Service
class OrdineService {

    private final ArticoloRepository articoli;
    private final OrdineRepository ordini;

    OrdineService(ArticoloRepository articoli, OrdineRepository ordini) {
        this.articoli = articoli;
        this.ordini = ordini;
    }

    @Transactional
    OrdineId crea(RichiestaOrdine richiesta) {
        List<RigaOrdine> righe = richiesta.righe().stream()
                .map(riga -> {
                    var articolo = articoli.findById(riga.sku())
                            .orElseThrow(() -> new IllegalArgumentException("articolo sconosciuto: " + riga.sku()));
                    articolo.scarica(riga.quantita());
                    return new RigaOrdine(riga.sku(), riga.quantita(), riga.prezzo().importo());
                })
                .toList();

        var ordine = new Ordine(UUID.randomUUID(), richiesta.idCliente(), righe);
        ordini.save(ordine);
        return new OrdineId(ordine.id());
    }
}
