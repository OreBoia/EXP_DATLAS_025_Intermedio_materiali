package com.shopflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.shopflow.ordini.OrdineConfermato;
import com.shopflow.ordini.spi.DisponibilitaMagazzino;
import com.shopflow.ordini.spi.MagazzinoNonDisponibileException;
import com.shopflow.ordini.spi.ScaricoMagazzino;
import com.shopflow.ordini.spi.StockInsufficienteException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

// Flusso HTTP di order-service. Il magazzino non è più nel processo: le sue porte sono mock
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import({TestcontainersConfiguration.class, FlussoOrdineTest.AscoltoEventi.class})
class FlussoOrdineTest {

    @Autowired RestTestClient client;
    @Autowired JdbcClient jdbc;
    @Autowired Ricevuti ricevuti;
    @MockitoBean ScaricoMagazzino scarico;
    @MockitoBean DisponibilitaMagazzino disponibilita;

    // La richiesta è gestita da un thread del server: serve un listener, non basta @RecordApplicationEvents
    @TestConfiguration(proxyBeanMethods = false)
    static class AscoltoEventi {
        @Bean
        Ricevuti ricevuti() {
            return new Ricevuti();
        }
    }

    static class Ricevuti {
        final List<OrdineConfermato> eventi = new CopyOnWriteArrayList<>();

        @EventListener
        void su(OrdineConfermato evento) {
            eventi.add(evento);
        }
    }

    @BeforeEach
    void dieciPezzi() {
        given(disponibilita.disponibilita(anyString())).willReturn(10);
    }

    @Test
    void ordineCreatoScaricaLoStockEPubblicaLEvento() {
        var id = invia(richiesta("ABC-1", 3, "12.00"))
                .expectStatus().isCreated()
                .expectBody(Map.class).returnResult().getResponseBody()
                .get("valore");

        verify(scarico).scarica("ABC-1", 3);
        assertThat(ricevuti.eventi).hasSize(1);                          // MG7 lo porterà fuori dal processo

        client.get().uri("/api/ordini/{id}", id).header("X-API-Version", "2.0")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totale.importo").isEqualTo(36.0)
                .jsonPath("$.totale.valuta").isEqualTo("EUR");
    }

    @Test
    void disponibilitaInsufficienteDa409SenzaChiamareLoScarico() {
        invia(richiesta("ABC-1", 50, "12.00"))
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody().jsonPath("$.sku").isEqualTo("ABC-1");

        verify(scarico, never()).scarica(anyString(), org.mockito.ArgumentMatchers.anyInt());
        assertThat(ordini()).isZero();
    }

    @Test
    void scaricoRifiutatoDa409ENonLasciaOrdini() {
        willThrow(new StockInsufficienteException("ABC-1")).given(scarico).scarica("ABC-1", 3);

        invia(richiesta("ABC-1", 3, "12.00")).expectStatus().isEqualTo(HttpStatus.CONFLICT);
        assertThat(ordini()).isZero();
    }

    @Test
    void magazzinoNonDisponibileDa503() {
        willThrow(new MagazzinoNonDisponibileException(new IllegalStateException("giù")))
                .given(scarico).scarica("ABC-1", 3);

        invia(richiesta("ABC-1", 3, "12.00")).expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(ordini()).isZero();
    }

    @Test
    void richiestaSenzaRigheDa400() {
        invia(Map.of("idCliente", "C-1", "righe", List.of())).expectStatus().isBadRequest();
    }

    @AfterEach
    void pulisci() {
        for (var tabella : new String[] {"righe_ordine", "ordini", "tentativi_pagamento"})
            jdbc.sql("delete from " + tabella).update();
    }

    private RestTestClient.ResponseSpec invia(Object corpo) {
        return client.post().uri("/api/ordini").contentType(MediaType.APPLICATION_JSON).body(corpo).exchange();
    }

    private long ordini() {
        return jdbc.sql("select count(*) from ordini").query(Long.class).single();
    }

    private static Map<String, Object> richiesta(String sku, int quantita, String prezzo) {
        return Map.of("idCliente", "C-1", "righe", List.of(Map.of(
                "sku", sku, "quantita", quantita,
                "prezzo", Map.of("importo", prezzo, "valuta", "EUR"))));
    }
}
