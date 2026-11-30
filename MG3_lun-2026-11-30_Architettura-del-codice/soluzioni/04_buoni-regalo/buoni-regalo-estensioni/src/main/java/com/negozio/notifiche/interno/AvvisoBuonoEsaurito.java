package com.negozio.notifiche.interno;

import com.negozio.buoni.BuonoEsaurito;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Dipende da buoni solo per il tipo dell'evento
@Component
class AvvisoBuonoEsaurito {

    private static final Logger log = LoggerFactory.getLogger(AvvisoBuonoEsaurito.class);

    @EventListener
    void su(BuonoEsaurito evento) {
        log.info("Il buono {} è esaurito: avviso inviato (simulato)", evento.id().valore());
    }
}
