package com.shopflow.comune.audit;

import java.time.Instant;
import java.util.LinkedHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

// Destinazione dell'audit: scrive nel log una riga JSON che altri strumenti (raccolta log, allarmi) leggono.
// Il formato è un contratto indipendente dall'API REST, per questo il registro ha un mapper TUTTO SUO.
// Nei test il registro si sostituisce con un mock (MG4)
@Component
public class RegistroAudit {

    private static final Logger log = LoggerFactory.getLogger(RegistroAudit.class);

    // Jackson 3: mapper immutabile (si configura con il builder), java.time è già incluso.
    // Le date escono in ISO-8601 di default: chi legge i log si aspetta ancora il numero, quindi si riattivano i timestamp
    private final ObjectMapper mapper = JsonMapper.builder()
            .enable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    public void scrivi(String azione, String metodo, Object esito) {
        log.info("AUDIT {}", comeJson(Instant.now(), azione, metodo, esito));
    }

    // Una riga JSON per voce, con le chiavi in ordine fisso: quando, azione, metodo, esito
    String comeJson(Instant quando, String azione, String metodo, Object esito) {
        var voce = new LinkedHashMap<String, Object>();
        voce.put("quando", quando);
        voce.put("azione", azione);
        voce.put("metodo", metodo);
        voce.put("esito", esito);
        try {
            return mapper.writeValueAsString(voce);
        } catch (JacksonException e) {                            // Jackson 3: eccezione NON controllata
            return "{\"errore\":\"voce di audit non serializzabile\"}";
        }
    }
}
