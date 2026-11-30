package com.noleggio;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.client.RestTestClient;

// Comportamento visto da fuori: deve restare verde mentre spostate il codice. Non va modificato
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class NoleggioApiTest {

    @Autowired RestTestClient client;

    @Test
    void elencaSoloLeBicicletteDisponibili() {
        client.get().uri("/biciclette/disponibili").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(3)
                .jsonPath("$[0].id").isEqualTo("B1")
                .jsonPath("$[2].id").isEqualTo("E1");
    }

    @Test
    void unaBiciclettaNoleggiataNonEPiuDisponibile() {
        avvia("B1");

        client.get().uri("/biciclette/disponibili").exchange()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].id").isEqualTo("B2");
    }

    @Test
    void laRestituzioneCalcolaIlCostoELiberaLaBicicletta() {
        var id = avvia("E1");

        client.post().uri("/noleggi/{id}/restituzione", id).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.chiuso").isEqualTo(true)
                .jsonPath("$.costo").isEqualTo(5.0);

        client.get().uri("/noleggi/{id}", id).exchange()
                .expectBody().jsonPath("$.chiuso").isEqualTo(true);
        client.get().uri("/biciclette/disponibili").exchange()
                .expectBody().jsonPath("$.length()").isEqualTo(3);
    }

    @Test
    void biciclettaNonDisponibileDa409() {
        richiestaNoleggio("E2").expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void secondaRestituzioneDa409() {
        var id = avvia("B2");
        client.post().uri("/noleggi/{id}/restituzione", id).exchange().expectStatus().isOk();

        client.post().uri("/noleggi/{id}/restituzione", id).exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void noleggioInesistenteDa404() {
        client.get().uri("/noleggi/{id}", "manca").exchange().expectStatus().isNotFound();
    }

    private String avvia(String biciclettaId) {
        var corpo = richiestaNoleggio(biciclettaId)
                .expectStatus().isCreated()
                .expectBody(Map.class).returnResult().getResponseBody();
        assertThat(corpo).containsEntry("chiuso", false);
        return (String) corpo.get("id");
    }

    private RestTestClient.ResponseSpec richiestaNoleggio(String biciclettaId) {
        return client.post().uri("/noleggi")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("biciclettaId", biciclettaId, "cliente", "Anna"))
                .exchange();
    }
}
