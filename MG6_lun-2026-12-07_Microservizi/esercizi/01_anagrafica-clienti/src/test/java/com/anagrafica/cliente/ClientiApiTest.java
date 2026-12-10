package com.anagrafica.cliente;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

// Il servizio Anagrafica visto da fuori: deve restare verde. Non va modificato
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class ClientiApiTest {

    @Autowired RestTestClient client;

    @Test
    void trovaUnClienteEsistente() {
        client.get().uri("/clienti/1").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.nome").isEqualTo("Anna Rossi");
    }

    @Test
    void clienteInesistenteDa404() {
        client.get().uri("/clienti/999").exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void creaUnClienteEPoiLoRitrova() {
        client.post().uri("/clienti")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("nome", "Luca Bianchi", "email", "luca.bianchi@example.com"))
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().exists("Location");

        client.get().uri("/clienti/2").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.nome").isEqualTo("Luca Bianchi");
    }
}
