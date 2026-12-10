package com.shopflow.ordini.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopflow.TestcontainersConfiguration;
import com.shopflow.ordini.spi.DisponibilitaMagazzino;
import com.shopflow.ordini.spi.MagazzinoNonDisponibileException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

// MG6 Avanzato: il retry agisce tramite il proxy, quindi serve il contesto Spring
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DisponibilitaRetryTest {

    @MockitoBean InventoryClient client;
    @Autowired DisponibilitaMagazzino magazzino;

    @Test
    void riuscitoAlTerzoTentativo() {
        when(client.giacenza("ABC-1"))
                .thenThrow(new ResourceAccessException("timeout"), new ResourceAccessException("timeout"))
                .thenReturn(new InventoryClient.Giacenza(5));

        assertThat(magazzino.disponibilita("ABC-1")).isEqualTo(5);
        verify(client, times(3)).giacenza("ABC-1");                       // 1 tentativo + 2 ripetizioni
    }

    @Test
    void dopoTreTentativiFallitiIlMagazzinoENonDisponibile() {
        when(client.giacenza("ABC-2")).thenThrow(new ResourceAccessException("timeout"));

        assertThatThrownBy(() -> magazzino.disponibilita("ABC-2"))
                .isInstanceOf(MagazzinoNonDisponibileException.class);
        verify(client, times(3)).giacenza("ABC-2");
    }

    @Test
    void gliErrori4xxNonSiRipetono() {
        when(client.giacenza("XYZ")).thenThrow(HttpClientErrorException.create(
                HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], null));

        assertThatThrownBy(() -> magazzino.disponibilita("XYZ")).isInstanceOf(IllegalArgumentException.class);
        verify(client, times(1)).giacenza("XYZ");
    }
}
