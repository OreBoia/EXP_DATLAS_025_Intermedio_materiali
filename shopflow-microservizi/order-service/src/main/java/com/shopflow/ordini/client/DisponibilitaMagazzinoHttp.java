package com.shopflow.ordini.client;

import com.shopflow.ordini.spi.DisponibilitaMagazzino;
import com.shopflow.ordini.spi.MagazzinoNonDisponibileException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

@Component
class DisponibilitaMagazzinoHttp implements DisponibilitaMagazzino {

    private final LetturaGiacenza lettura;                // il retry agisce sulle chiamate tra bean (proxy)

    DisponibilitaMagazzinoHttp(LetturaGiacenza lettura) {
        this.lettura = lettura;
    }

    @Override
    public int disponibilita(String sku) {
        try {
            return lettura.leggi(sku).quantita();
        } catch (HttpClientErrorException.NotFound e) {
            throw new IllegalArgumentException("articolo sconosciuto: " + sku);
        } catch (HttpServerErrorException | ResourceAccessException | IllegalStateException e) {
            throw new MagazzinoNonDisponibileException(e);
        }
    }
}
