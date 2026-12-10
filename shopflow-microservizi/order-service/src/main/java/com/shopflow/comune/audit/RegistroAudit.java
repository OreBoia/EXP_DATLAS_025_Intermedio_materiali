package com.shopflow.comune.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

// Destinazione dell'audit. Per ora scrive nel log; nei test si sostituisce con @MockitoBean (MG4)
@Component
public class RegistroAudit {

    private static final Logger log = LoggerFactory.getLogger(RegistroAudit.class);

    public void scrivi(String azione, String metodo, Object esito) {
        log.info("AUDIT azione={} metodo={} esito={}", azione, metodo, esito);
    }
}
