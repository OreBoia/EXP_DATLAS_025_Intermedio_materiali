package com.iscrizioni;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class ContabilitaSimulata implements Contabilita {

    private static final Logger log = LoggerFactory.getLogger(ContabilitaSimulata.class);

    @Override
    public void registraQuota(Long iscrizioneId) {
        log.info("Quota registrata per l'iscrizione {}", iscrizioneId);
    }
}
