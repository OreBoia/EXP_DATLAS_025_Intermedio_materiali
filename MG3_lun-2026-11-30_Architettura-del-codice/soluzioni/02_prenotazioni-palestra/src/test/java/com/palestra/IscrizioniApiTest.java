package com.palestra;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.client.RestTestClient;

// Comportamento visto da fuori: deve restare verde dopo la correzione. Non va modificato
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class IscrizioniApiTest {

    @Autowired RestTestClient client;

    @ParameterizedTest
    @ValueSource(strings = {"anna", "bruno"})       // bruno: l'abbonamento scade oggi
    void conAbbonamentoValidoSiIscrive(String socio) {
        iscrivi("pilates", socio).expectStatus().isCreated();

        client.get().uri("/corsi").exchange()
                .expectBody()
                .jsonPath("$[0].id").isEqualTo("pilates")
                .jsonPath("$[0].postiLiberi").isEqualTo(9);
    }

    @ParameterizedTest
    @ValueSource(strings = {"carla", "dario", "sconosciuto"})   // scaduto, sospeso, senza abbonamento
    void senzaAbbonamentoValidoDa422(String socio) {
        iscrivi("pilates", socio).expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void corsoCompletoDa409() {
        iscrivi("yoga", "anna").expectStatus().isCreated();

        iscrivi("yoga", "elena").expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void doppiaIscrizioneDa409() {
        iscrivi("pilates", "anna").expectStatus().isCreated();

        iscrivi("pilates", "anna").expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void corsoInesistenteDa404() {
        iscrivi("manca", "anna").expectStatus().isNotFound();
    }

    private RestTestClient.ResponseSpec iscrivi(String corso, String socio) {
        return client.post().uri("/corsi/{corso}/iscrizioni", corso)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("socioId", socio))
                .exchange();
    }
}
