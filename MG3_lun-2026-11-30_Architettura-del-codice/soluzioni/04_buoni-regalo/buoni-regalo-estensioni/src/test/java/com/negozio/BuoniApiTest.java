package com.negozio;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class BuoniApiTest {

    @Autowired RestTestClient client;

    @Test
    void siEmetteSiSpendeESiRilegge() {
        var id = emetti("50");

        spendi(id, "20").expectStatus().isOk();

        client.get().uri("/buoni/{id}", id).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.saldo").isEqualTo(30.0)
                .jsonPath("$.stato").isEqualTo("ATTIVO")
                .jsonPath("$.scadenza").exists();
    }

    @Test
    void spendendoTuttoIlBuonoEEsaurito() {
        var id = emetti("10");

        spendi(id, "10").expectStatus().isOk()
                .expectBody().jsonPath("$.stato").isEqualTo("ESAURITO");
    }

    @Test
    void regolaViolataDa422() {
        client.post().uri("/buoni").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("importo", 5))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);

        spendi(emetti("50"), "60").expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void buonoInesistenteDa404() {
        var manca = "00000000-0000-0000-0000-000000000000";

        client.get().uri("/buoni/{id}", manca).exchange().expectStatus().isNotFound();
        spendi(manca, "1").expectStatus().isNotFound();
    }

    private String emetti(String importo) {
        var corpo = client.post().uri("/buoni").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("importo", importo))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Map.class).returnResult().getResponseBody();
        return (String) corpo.get("id");
    }

    private RestTestClient.ResponseSpec spendi(String id, String importo) {
        return client.post().uri("/buoni/{id}/spese", id).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("importo", importo))
                .exchange();
    }
}
