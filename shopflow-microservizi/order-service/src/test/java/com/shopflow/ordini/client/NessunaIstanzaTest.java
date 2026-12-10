package com.shopflow.ordini.client;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopflow.TestcontainersConfiguration;
import com.shopflow.ordini.spi.DisponibilitaMagazzino;
import com.shopflow.ordini.spi.MagazzinoNonDisponibileException;
import com.shopflow.ordini.spi.ScaricoMagazzino;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

// Nessuna istanza di inventory-service registrata: il LoadBalancer non ha dove mandare la richiesta
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class NessunaIstanzaTest {

    @Autowired ScaricoMagazzino scarico;
    @Autowired DisponibilitaMagazzino disponibilita;

    @Test
    void ilMagazzinoRisultaNonDisponibile() {
        assertThatThrownBy(() -> scarico.scarica("ABC-1", 1)).isInstanceOf(MagazzinoNonDisponibileException.class);
        assertThatThrownBy(() -> disponibilita.disponibilita("ABC-1"))
                .isInstanceOf(MagazzinoNonDisponibileException.class);
    }
}
