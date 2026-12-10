package com.hotel.prenotazioni;

import static org.assertj.core.api.Assertions.assertThat;

import com.hotel.fatturazione.FatturaRepository;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.client.RestTestClient;

// Comportamento visto da fuori: deve restare verde mentre spostate il codice. Non va modificato
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PrenotazioniApiTest {

    @Autowired RestTestClient client;
    @Autowired FatturaRepository fatture;

    @Test
    void prenotazioneLiberaDa201EEmetteLaFattura() {
        long fatturePrima = fatture.count();

        client.post().uri("/prenotazioni")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("cameraId", 1, "cliente", "Anna Rossi",
                        "arrivo", "2027-01-10", "partenza", "2027-01-12"))
                .exchange()
                .expectStatus().isCreated();

        assertThat(fatture.count()).isEqualTo(fatturePrima + 1);
    }

    @Test
    void sovrapposizioneDa409() {
        prenotaCamera1("2027-01-10", "2027-01-12").expectStatus().isCreated();

        prenotaCamera1("2027-01-11", "2027-01-13").expectStatus().isEqualTo(409);
    }

    @Test
    void cameraInesistenteDa400() {
        client.post().uri("/prenotazioni")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("cameraId", 999, "cliente", "Anna Rossi",
                        "arrivo", "2027-01-10", "partenza", "2027-01-12"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    private RestTestClient.ResponseSpec prenotaCamera1(String arrivo, String partenza) {
        return client.post().uri("/prenotazioni")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("cameraId", 1, "cliente", "Luca Bianchi",
                        "arrivo", arrivo, "partenza", partenza))
                .exchange();
    }
}
