package com.shopflow.ordini.client;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import com.shopflow.ordini.spi.MagazzinoNonDisponibileException;
import com.shopflow.ordini.spi.StockInsufficienteException;
import java.net.SocketTimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

// MG6: l'adattatore contro un server finto, senza avviare nulla. Verifica la traduzione degli errori,
// NON l'accordo con il server vero (quello è in ArticoliControllerTest di inventory-service)
class ScaricoMagazzinoHttpTest {

    private MockRestServiceServer server;
    private ScaricoMagazzinoHttp adattatore;

    @BeforeEach
    void prepara() {
        var builder = RestClient.builder().baseUrl("http://inventory");
        server = MockRestServiceServer.bindTo(builder).build();
        var client = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
                .build().createClient(InventoryClient.class);
        adattatore = new ScaricoMagazzinoHttp(client);
    }

    @Test
    void successo() {
        server.expect(requestTo("http://inventory/api/articoli/ABC-1/scarico"))
                .andExpect(content().json("{\"quantita\":5}"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));
        assertThatCode(() -> adattatore.scarica("ABC-1", 5)).doesNotThrowAnyException();
        server.verify();
    }

    @Test
    void conflittoDiventaStockInsufficiente() {
        rispondi(withStatus(HttpStatus.CONFLICT));
        assertThatThrownBy(() -> adattatore.scarica("ABC-1", 5)).isInstanceOf(StockInsufficienteException.class);
    }

    @Test
    void notFoundDiventaRichiestaNonValida() {
        rispondi(withStatus(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> adattatore.scarica("ABC-1", 5)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void erroreDelServerDiventaMagazzinoNonDisponibile() {
        rispondi(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertThatThrownBy(() -> adattatore.scarica("ABC-1", 5))
                .isInstanceOf(MagazzinoNonDisponibileException.class);
    }

    @Test
    void timeoutDiventaMagazzinoNonDisponibile() {
        rispondi(withException(new SocketTimeoutException("read timed out")));
        assertThatThrownBy(() -> adattatore.scarica("ABC-1", 5))
                .isInstanceOf(MagazzinoNonDisponibileException.class);
    }

    private void rispondi(ResponseCreator risposta) {
        server.expect(requestTo("http://inventory/api/articoli/ABC-1/scarico")).andRespond(risposta);
    }
}
