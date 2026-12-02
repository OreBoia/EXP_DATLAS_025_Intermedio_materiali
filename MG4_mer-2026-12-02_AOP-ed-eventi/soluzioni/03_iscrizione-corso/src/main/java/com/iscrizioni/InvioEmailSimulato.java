package com.iscrizioni;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class InvioEmailSimulato implements InvioEmail {

    private static final Logger log = LoggerFactory.getLogger(InvioEmailSimulato.class);

    @Override
    public void invia(String destinatario, String oggetto) {
        log.info("E-mail simulata a {}: {}", destinatario, oggetto);
    }
}
