package com.consegne.tariffa;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

// Chiamante ingenuo: nessun timeout, nessun retry, nessun limite di concorrenza.
// È il punto di partenza dell'esercizio: va costruito il chiamante robusto.
@Component
public class TariffaClient {

    private final RestClient client;

    public TariffaClient(@Value("${tariffe.url}") String url) {
        this.client = RestClient.builder().baseUrl(url).build();
    }

    public BigDecimal calcola(String zona, int km) {
        return client.get()
                .uri(u -> u.path("/tariffe").queryParam("zona", zona).queryParam("km", km).build())
                .retrieve()
                .body(Tariffa.class)
                .prezzo();
    }
}
