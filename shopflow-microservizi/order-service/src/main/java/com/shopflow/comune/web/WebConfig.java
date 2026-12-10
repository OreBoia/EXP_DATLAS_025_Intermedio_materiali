package com.shopflow.comune.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// MG2 Intermedio: versionamento nativo delle API (Spring Framework 7)
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        configurer
            .useRequestHeader("X-API-Version")      // il client indica la versione nell'header
            .addSupportedVersions("1.0", "2.0")     // versioni accettate
            .setVersionRequired(false)              // senza header i vecchi client continuano a funzionare
            .setDefaultVersion("1.0");              // ...e ricevono la v1
    }
}
