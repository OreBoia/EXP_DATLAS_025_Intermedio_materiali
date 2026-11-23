package com.shopflow;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

// Flusso completo su HTTP: ordini -> magazzino (scarico, stessa transazione) -> pagamenti -> evento -> magazzino
// MG2: RestTestClient (+ @AutoConfigureRestTestClient, modulo spring-boot-resttestclient)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "shopflow.dati-demo=false")
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class FlussoOrdineTest {

    @Autowired RestTestClient client;
    @Autowired JdbcClient jdbc;

    @BeforeEach
    void articoli() {
        jdbc.sql("insert into articoli(sku, descrizione, giacenza, versione) values ('ABC-1', 'Tazza', 10, 0)").update();
    }

    @Test
    void ordineCreatoScaricaLoStockEPreparaLaSpedizione() {
        var id = client.post().uri("/ordini")
                .contentType(MediaType.APPLICATION_JSON)
                .body(richiesta("ABC-1", 3, "12.00"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Map.class).returnResult().getResponseBody()
                .get("valore");

        // scarico nella stessa transazione dell'ordine (MG5)
        assertThat(giacenza("ABC-1")).isEqualTo(7);
        // evento OrdineConfermato gestito dopo il commit (MG4) e registro eventi completato (MG5)
        assertThat(jdbc.sql("select count(*) from spedizioni_da_preparare").query(Long.class).single()).isOne();
        assertThat(jdbc.sql("select count(*) from event_publication").query(Long.class).single())
                .as("con completion-mode=archive gli eventi completati escono da event_publication").isZero();
        assertThat(jdbc.sql("select count(*) from event_publication_archive").query(Long.class).single()).isOne();

        // lettura v2 dello stesso ordine
        client.get().uri("/ordini/{id}", id).header("X-API-Version", "2.0")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totale.importo").isEqualTo(36.0)
                .jsonPath("$.totale.valuta").isEqualTo("EUR");
    }

    @Test
    void stockInsufficienteDa409ENonLasciaTracce() {
        client.post().uri("/ordini")
                .contentType(MediaType.APPLICATION_JSON)
                .body(richiesta("ABC-1", 50, "12.00"))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody().jsonPath("$.sku").isEqualTo("ABC-1");

        assertThat(giacenza("ABC-1")).isEqualTo(10);
        assertThat(jdbc.sql("select count(*) from ordini").query(Long.class).single()).isZero();
    }

    @Test
    void richiestaSenzaRigheDa400() {
        client.post().uri("/ordini")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("idCliente", "C-1", "righe", java.util.List.of()))
                .exchange()
                .expectStatus().isBadRequest();
    }

    // Il mapper rifiuta i campi sconosciuti (vedi comune.web.JsonConfig)
    @Test
    void campoSconosciutoNellaRichiestaDa400() {
        var corpo = new java.util.HashMap<>(richiesta("ABC-1", 1, "12.00"));
        corpo.put("scontoSegreto", 99);
        client.post().uri("/ordini")
                .contentType(MediaType.APPLICATION_JSON)
                .body(corpo)
                .exchange()
                .expectStatus().isBadRequest();

        assertThat(giacenza("ABC-1")).isEqualTo(10);
    }

    @AfterEach
    void pulisci() {
        for (var tabella : new String[] {"righe_ordine", "ordini", "tentativi_pagamento", "spedizioni_da_preparare",
                "articoli", "event_publication", "event_publication_archive"})
            jdbc.sql("delete from " + tabella).update();
    }

    private int giacenza(String sku) {
        return jdbc.sql("select giacenza from articoli where sku = ?").param(sku).query(Integer.class).single();
    }

    private static Map<String, Object> richiesta(String sku, int quantita, String prezzo) {
        return Map.of("idCliente", "C-1", "righe", java.util.List.of(Map.of(
                "sku", sku, "quantita", quantita,
                "prezzo", Map.of("importo", prezzo, "valuta", "EUR"))));
    }
}
