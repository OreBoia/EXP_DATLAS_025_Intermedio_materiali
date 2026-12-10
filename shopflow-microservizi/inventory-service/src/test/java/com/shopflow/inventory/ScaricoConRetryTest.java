package com.shopflow.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

// MG5 + MG6: @Version e retry con PostgreSQL vero
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ScaricoConRetryTest {

    @Autowired ScaricoConRetry scarico;
    @Autowired ArticoloJpaRepository articoli;
    @MockitoSpyBean ScaricoService servizio;

    @BeforeEach
    void dati() {
        articoli.save(new ArticoloEntity("ABC-1", "Tazza", 1));
    }

    @AfterEach
    void pulisci() {
        articoli.deleteAll();
    }

    @Test
    void ripeteDopoUnConflittoDiVersione() {
        doThrow(new ObjectOptimisticLockingFailureException(ArticoloEntity.class, "ABC-1"))
                .doCallRealMethod()
                .when(servizio).scarica("ABC-1", 1);

        scarico.scarica("ABC-1", 1);

        verify(servizio, times(2)).scarica("ABC-1", 1);
        assertThat(giacenza()).isZero();
    }

    @Test
    void dueScarichiConcorrentiDellUltimoPezzoNeRiesceUnoSolo() throws Exception {
        var via = new CountDownLatch(1);
        var riusciti = 0;
        var falliti = new ArrayList<Throwable>();
        try (var executor = Executors.newFixedThreadPool(2)) {
            var esiti = new ArrayList<Future<?>>();
            for (int i = 0; i < 2; i++)
                esiti.add(executor.submit(() -> {
                    via.await();
                    scarico.scarica("ABC-1", 1);
                    return null;
                }));
            via.countDown();
            for (var esito : esiti) {
                try {
                    esito.get();
                    riusciti++;
                } catch (java.util.concurrent.ExecutionException e) {
                    falliti.add(e.getCause());
                }
            }
        }
        assertThat(riusciti).isOne();
        assertThat(falliti).singleElement().isInstanceOf(StockInsufficienteException.class);
        assertThat(giacenza()).isZero();
    }

    private int giacenza() {
        return articoli.findById("ABC-1").orElseThrow().giacenza();
    }
}
