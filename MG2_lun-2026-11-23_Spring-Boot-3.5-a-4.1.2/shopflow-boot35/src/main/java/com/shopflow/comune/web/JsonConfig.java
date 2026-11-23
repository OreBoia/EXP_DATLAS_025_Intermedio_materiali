package com.shopflow.comune.web;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.DeserializationFeature;

// Personalizza il mapper JSON di Boot 4 (Jackson 3, JsonMapper immutabile: si configura con il builder): il contratto dell'API rifiuta i campi sconosciuti
@Configuration
public class JsonConfig {

    @Bean
    JsonMapperBuilderCustomizer rifiutaCampiSconosciuti() {
        return builder -> builder.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }
}
