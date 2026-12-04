package com.biglietteria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// Niente @Transactional: i due thread devono fare commit veri, ognuno nella sua transazione
@SpringBootTest
class AcquistoConcorrenteTest {

    @Autowired AcquistoService acquistoSenzaRetry;
    @Autowired AcquistoConRetry acquistoConRetry;
    @Autowired ConcertoRepository concerti;
    @Autowired JdbcClient jdbc;
    @MockitoBean Listino listino;

    @BeforeEach
    void entrambiLeggonoPrimaCheUnoScriva() {
        // Le prime due chiamate al listino (una per thread) si aspettano a vicenda: a quel punto
        // entrambi hanno già letto la stessa disponibilità. Così il conflitto si ripete a ogni esecuzione.
        var barriera = new CyclicBarrier(2);
        var chiamate = new AtomicInteger();
        doAnswer(invocazione -> {
            if (chiamate.incrementAndGet() <= 2) {
                barriera.await(5, TimeUnit.SECONDS);
            }
            return new BigDecimal("45.00");
        }).when(listino).prezzo(any(), anyString());
    }

    @AfterEach
    void pulisci() {
        jdbc.sql("delete from biglietto").update();
        jdbc.sql("delete from concerto").update();
    }

    @Test
    void conVersionUnSoloAcquistoRiesceSullUltimoBiglietto() {
        var concertoId = concerti.save(new Concerto("Rock in Piazza", 1)).getId();

        var esiti = inParallelo(concertoId, acquistoSenzaRetry::acquista);

        assertThat(esiti).filteredOn(e -> e instanceof Long).hasSize(1);
        assertThat(esiti).filteredOn(e -> e instanceof ObjectOptimisticLockingFailureException).hasSize(1);
        assertThat(bigliettiVenduti()).isEqualTo(1);   // senza @Version: 2
        assertThat(disponibili(concertoId)).isZero();
    }

    @Test
    void conIlRetryEntrambiComprano() {
        var concertoId = concerti.save(new Concerto("Rock in Piazza", 2)).getId();

        var esiti = inParallelo(concertoId, acquistoConRetry::acquista);

        assertThat(esiti).allMatch(e -> e instanceof Long);
        assertThat(bigliettiVenduti()).isEqualTo(2);
        assertThat(disponibili(concertoId)).isZero();
        verify(listino, times(3)).prezzo(any(), anyString());   // il secondo ha riletto e riprovato
    }

    @Test
    void ilSecondoRiceveUnMessaggioChiaroQuandoIBigliettiSonoFiniti() {
        var concertoId = concerti.save(new Concerto("Rock in Piazza", 1)).getId();

        var esiti = inParallelo(concertoId, acquistoConRetry::acquista);

        assertThat(esiti).filteredOn(e -> e instanceof Long).hasSize(1);
        assertThat(esiti).filteredOn(e -> e instanceof BigliettiEsauritiException)
                .singleElement()
                .extracting(e -> ((Exception) e).getMessage())
                .isEqualTo("Biglietti esauriti per \"Rock in Piazza\"");
        assertThat(bigliettiVenduti()).isEqualTo(1);
        verify(listino, times(2)).prezzo(any(), anyString());   // al nuovo tentativo si ferma prima del prezzo
    }

    @Test
    void ilRetrySiFermaDopoQuattroTentativi() {
        var concertoId = concerti.save(new Concerto("Rock in Piazza", 10)).getId();
        // simula un conflitto che si ripresenta a ogni tentativo
        doThrow(new ObjectOptimisticLockingFailureException(Concerto.class, concertoId))
                .when(listino).prezzo(any(), anyString());

        assertThatThrownBy(() -> acquistoConRetry.acquista(concertoId, "Anna"))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);

        verify(listino, times(4)).prezzo(any(), anyString());   // 1 + maxRetries 3
        assertThat(bigliettiVenduti()).isZero();
    }

    /** Due acquirenti partono insieme; per ciascuno restituisce l'id del biglietto o l'eccezione ricevuta. */
    private List<Object> inParallelo(Long concertoId, BiFunction<Long, String, Long> acquisto) {
        try (var esecutore = Executors.newFixedThreadPool(2)) {
            var anna = CompletableFuture.supplyAsync(() -> acquisto.apply(concertoId, "Anna"), esecutore);
            var luca = CompletableFuture.supplyAsync(() -> acquisto.apply(concertoId, "Luca"), esecutore);
            return List.of(esito(anna), esito(luca));
        }
    }

    private Object esito(CompletableFuture<Long> acquisto) {
        try {
            return acquisto.join();
        } catch (CompletionException e) {
            return e.getCause();
        }
    }

    private long bigliettiVenduti() {
        return jdbc.sql("select count(*) from biglietto").query(Long.class).single();
    }

    private int disponibili(Long concertoId) {
        return jdbc.sql("select biglietti_disponibili from concerto where id = ?")
                .param(concertoId).query(Integer.class).single();
    }
}
