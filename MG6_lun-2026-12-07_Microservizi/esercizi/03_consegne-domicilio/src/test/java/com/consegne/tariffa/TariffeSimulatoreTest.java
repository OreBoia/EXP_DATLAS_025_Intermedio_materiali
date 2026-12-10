package com.consegne.tariffa;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;

// Verifica che il simulatore si comporti come descritto. Non va modificato
class TariffeSimulatoreTest {

    @Test
    void dueRichiesteSuTreFallisconoLaTerzaRiescePiuLenta() throws Exception {
        HttpClient http = HttpClient.newHttpClient();
        try (TariffeSimulatore simulatore = new TariffeSimulatore()) {
            assertThat(stato(http, simulatore)).isEqualTo(503);
            assertThat(stato(http, simulatore)).isEqualTo(503);

            long inizio = System.nanoTime();
            assertThat(stato(http, simulatore)).isEqualTo(200);
            assertThat(Duration.ofNanos(System.nanoTime() - inizio)).isGreaterThanOrEqualTo(Duration.ofMillis(900));

            assertThat(simulatore.richieste()).isEqualTo(3);
        }
    }

    private static int stato(HttpClient http, TariffeSimulatore simulatore) throws Exception {
        HttpRequest richiesta = HttpRequest.newBuilder(URI.create(simulatore.url() + "/tariffe?zona=centro&km=5")).build();
        return http.send(richiesta, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
