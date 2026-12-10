package com.shopflow.ordini.interno;

import com.shopflow.ordini.CreaOrdine;
import com.shopflow.ordini.OrdineId;
import com.shopflow.ordini.RichiestaOrdine;
import com.shopflow.ordini.spi.DisponibilitaMagazzino;
import com.shopflow.ordini.spi.StockInsufficienteException;
import com.shopflow.pagamenti.PagamentoRifiutatoException;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

// MG6: le letture remote si fanno PRIMA di aprire la transazione, così non tengono occupata una connessione
// al database. Prende il posto di CreaOrdineConRetry (MG5): ripetere l'intero caso d'uso ripeterebbe anche la
// POST di scarico. Il retry sul @Version ora vive in inventory-service.
// Il controllo è solo un filtro: la garanzia resta lo scarico, che può comunque rispondere 409
@Primary
@Service
class CreaOrdineConVerificaDisponibilita implements CreaOrdine {

    private final DisponibilitaMagazzino magazzino;
    private final CreaOrdineService servizio;            // contiene @Transactional

    CreaOrdineConVerificaDisponibilita(DisponibilitaMagazzino magazzino, CreaOrdineService servizio) {
        this.magazzino = magazzino;
        this.servizio = servizio;
    }

    @Override
    public OrdineId esegui(RichiestaOrdine richiesta) throws PagamentoRifiutatoException {
        var richiesti = richiesta.righe().stream().collect(Collectors.groupingBy(
                RichiestaOrdine.Riga::sku, LinkedHashMap::new, Collectors.summingInt(RichiestaOrdine.Riga::quantita)));
        richiesti.forEach((sku, quantita) -> {
            if (magazzino.disponibilita(sku) < quantita) throw new StockInsufficienteException(sku);
        });
        return servizio.esegui(richiesta);
    }
}
