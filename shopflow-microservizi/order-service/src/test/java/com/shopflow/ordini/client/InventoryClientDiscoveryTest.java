package com.shopflow.ordini.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopflow.TestcontainersConfiguration;
import com.shopflow.ordini.spi.MagazzinoNonDisponibileException;
import com.shopflow.ordini.spi.ScaricoMagazzino;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

// MG6: il client vero (@LoadBalanced) risolve il NOME inventory-service. Al posto di Eureka c'è la discovery
// "semplice" di Spring Cloud, con un'istanza finta. Si controllano nome logico, trace ID e timeout
@SpringBootTest(properties = "shopflow.inventory.read-timeout=300ms")
@AutoConfigureTracing
@Import(TestcontainersConfiguration.class)
class InventoryClientDiscoveryTest {

    static final AtomicReference<String> traceparent = new AtomicReference<>();
    static final HttpServer server = avvia();

    @DynamicPropertySource
    static void istanza(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.inventory-service[0].uri",
                () -> "http://localhost:" + server.getAddress().getPort());
    }

    @Autowired ScaricoMagazzino magazzino;
    @Autowired RestClient.Builder builderDiDefault;      // quello che usa anche il client Eureka

    @Test
    void chiamaPerNomeEPropagaIlTraceId() {
        magazzino.scarica("ABC-1", 1);

        assertThat(traceparent.get()).as("header W3C traceparent verso inventory-service")
                .matches("00-[0-9a-f]{32}-[0-9a-f]{16}-0[01]");
    }

    @Test
    void unServizioLentoVieneInterrottoDalTimeout() {
        assertThatThrownBy(() -> magazzino.scarica("LENTO", 1)).isInstanceOf(MagazzinoNonDisponibileException.class);
    }

    @Test
    void ilBuilderDiDefaultNonRisolveINomiDiServizio() {
        var url = "http://localhost:" + server.getAddress().getPort() + "/api/articoli";
        // se fosse @LoadBalanced cercherebbe un servizio di nome "localhost" e fallirebbe
        assertThatCode(() -> builderDiDefault.build().get().uri(url).retrieve().toBodilessEntity())
                .doesNotThrowAnyException();
    }

    @AfterAll
    static void ferma() {
        server.stop(0);
    }

    private static HttpServer avvia() {
        try {
            var s = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            s.createContext("/api/articoli", e -> {
                traceparent.set(e.getRequestHeaders().getFirst("traceparent"));
                if (e.getRequestURI().getPath().contains("LENTO")) {
                    try {
                        Thread.sleep(1_000);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }
                e.sendResponseHeaders(204, -1);
                e.close();
            });
            s.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            s.start();
            return s;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
