package com.shopflow.ordini.client;

import com.shopflow.ordini.spi.MagazzinoNonDisponibileException;
import com.shopflow.ordini.spi.ScaricoMagazzino;
import com.shopflow.ordini.spi.StockInsufficienteException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

// MG6 Base: adattatore in uscita, prende il posto di ScaricoService (modulo magazzino). Il dominio non vede HTTP.
// NIENTE retry: lo scarico non è idempotente. Se la risposta si perde (timeout), il magazzino può aver già
// scaricato: servono una chiave di idempotenza (MG7) e una compensazione (MG9)
@Component
class ScaricoMagazzinoHttp implements ScaricoMagazzino {

    private final InventoryClient client;

    ScaricoMagazzinoHttp(InventoryClient client) {
        this.client = client;
    }

    @Override
    public void scarica(String sku, int quantita) {
        try {
            client.scarica(sku, new InventoryClient.RichiestaScarico(quantita));
        } catch (HttpClientErrorException.Conflict e) {              // 409: giacenza insufficiente
            throw new StockInsufficienteException(sku);
        } catch (HttpClientErrorException.NotFound e) {              // 404: come in MG5, richiesta non valida
            throw new IllegalArgumentException("articolo sconosciuto: " + sku);
        } catch (HttpServerErrorException | ResourceAccessException   // 5xx, timeout, rete
                 | IllegalStateException e) {                        // nessuna istanza registrata (LoadBalancer)
            throw new MagazzinoNonDisponibileException(e);
        }
    }
}
