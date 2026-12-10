package com.consegne.tariffa;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

// Il servizio tariffe guasto, per i test. Non va modificato.
// Richieste 1, 2, 4, 5, ... (due su tre): 503 immediato.
// Richieste 3, 6, 9, ... (una su tre): 1 secondo di attesa, poi 200 con il prezzo.
public final class TariffeSimulatore implements AutoCloseable {

    private final HttpServer server;
    private final AtomicInteger richieste = new AtomicInteger();

    public TariffeSimulatore() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/tariffe", this::gestisci);
        server.start();
    }

    public String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    // Quante richieste ha ricevuto il simulatore: serve per contare i tentativi
    public int richieste() {
        return richieste.get();
    }

    private void gestisci(HttpExchange exchange) throws IOException {
        int numero = richieste.incrementAndGet();
        if (numero % 3 == 0) {
            attendi(1000);
            rispondi(exchange, 200, "{\"prezzo\":12.50}");
        } else {
            rispondi(exchange, 503, "{\"errore\":\"servizio non disponibile\"}");
        }
    }

    private static void rispondi(HttpExchange exchange, int stato, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(stato, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void attendi(long millisecondi) {
        try {
            Thread.sleep(millisecondi);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
