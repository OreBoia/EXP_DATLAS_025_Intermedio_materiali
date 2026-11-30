package com.cinema;

import java.util.List;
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

// Comportamento visto da fuori: deve restare verde durante il refactoring. Non va modificato.
// Non usa @Transactional: ogni chiamata HTTP deve salvare davvero sul database
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BiglietteriaApiTest {

    @Autowired RestTestClient client;

    @Test
    void laPrenotazioneCalcolaIlTotaleESiRilegge() {
        var id = prenotaConSuccesso(1, List.of(4, 5, 6));

        client.get().uri("/prenotazioni/{id}", id).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.stato").isEqualTo("CONFERMATA")
                .jsonPath("$.cliente").isEqualTo("Anna")
                .jsonPath("$.posti.length()").isEqualTo(3)
                .jsonPath("$.totale").isEqualTo(25.5);
    }

    @Test
    void unPostoOccupatoDa409MaSoloNelloStessoSpettacolo() {
        prenotaConSuccesso(1, List.of(1, 2));

        prenota(1, List.of(2, 3)).expectStatus().isEqualTo(HttpStatus.CONFLICT);
        prenota(2, List.of(2)).expectStatus().isCreated();
    }

    @Test
    void lAnnullamentoRestaSalvatoELiberaIPosti() {
        var id = prenotaConSuccesso(1, List.of(7));

        client.post().uri("/prenotazioni/{id}/annullamento", id).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.stato").isEqualTo("ANNULLATA");

        // rilettura: lo stato deve essere finito nel database
        client.get().uri("/prenotazioni/{id}", id).exchange()
                .expectBody().jsonPath("$.stato").isEqualTo("ANNULLATA");
        prenota(1, List.of(7)).expectStatus().isCreated();
    }

    @Test
    void secondoAnnullamentoDa409() {
        var id = prenotaConSuccesso(1, List.of(8));
        client.post().uri("/prenotazioni/{id}/annullamento", id).exchange().expectStatus().isOk();

        client.post().uri("/prenotazioni/{id}/annullamento", id).exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 11})
    void postoFuoriSalaDa422(int posto) {
        prenota(2, List.of(posto)).expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void daUnoASeiPosti() {
        prenota(1, List.of()).expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        prenota(1, List.of(1, 2, 3, 4, 5, 6, 7)).expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        prenota(1, List.of(1, 2, 3, 4, 5, 6)).expectStatus().isCreated();
    }

    @Test
    void spettacoloOPrenotazioneInesistentiDanno404() {
        prenota(99, List.of(1)).expectStatus().isNotFound();
        client.get().uri("/prenotazioni/{id}", "00000000-0000-0000-0000-000000000000").exchange()
                .expectStatus().isNotFound();
    }

    private String prenotaConSuccesso(int spettacolo, List<Integer> posti) {
        var corpo = prenota(spettacolo, posti)
                .expectStatus().isCreated()
                .expectBody(Map.class).returnResult().getResponseBody();
        return (String) corpo.get("id");
    }

    private RestTestClient.ResponseSpec prenota(int spettacolo, List<Integer> posti) {
        return client.post().uri("/prenotazioni")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("spettacoloId", spettacolo, "cliente", "Anna", "posti", posti))
                .exchange();
    }
}
