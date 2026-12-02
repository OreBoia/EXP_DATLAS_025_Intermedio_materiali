package com.meteo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.meteo.client.MeteoClientConAspect;
import com.meteo.client.MeteoClientConRetryable;
import com.meteo.client.ServizioMeteoSimulato;
import com.meteo.client.TimeoutMeteoException;

@SpringBootTest
class RetryTest {

    @Autowired ServizioMeteoSimulato servizio;
    @Autowired MeteoClientConAspect conAspect;
    @Autowired MeteoClientConRetryable conRetryable;

    @Test
    void aspectSuperaDueTimeout() {
        servizio.reimposta(2);

        assertThat(conAspect.previsione("Pisa")).isEqualTo("Sereno a Pisa");
        assertThat(servizio.chiamate()).isEqualTo(3);
    }

    @Test
    void retryableSuperaDueTimeout() {
        servizio.reimposta(2);

        assertThat(conRetryable.previsione("Pisa")).isEqualTo("Sereno a Pisa");
        assertThat(servizio.chiamate()).isEqualTo(3);
    }

    @Test
    void aspectFaTreChiamateConAttesaFissa() {
        servizio.reimposta(Integer.MAX_VALUE);

        assertThatThrownBy(() -> conAspect.previsione("Pisa")).isInstanceOf(TimeoutMeteoException.class);

        assertThat(servizio.chiamate()).isEqualTo(3);
        // solo limiti inferiori (con un piccolo margine): i limiti superiori renderebbero il test instabile
        assertThat(servizio.pauseInMillis()).hasSize(2).allSatisfy(ms -> assertThat(ms).isGreaterThanOrEqualTo(95));
    }

    @Test
    void retryableFaQuattroChiamateConAttesaCrescente() {
        servizio.reimposta(Integer.MAX_VALUE);

        assertThatThrownBy(() -> conRetryable.previsione("Pisa")).isInstanceOf(TimeoutMeteoException.class);

        assertThat(servizio.chiamate()).isEqualTo(4);
        var pause = servizio.pauseInMillis();                     // circa 100, 200, 400 ms
        assertThat(pause).hasSize(3);
        assertThat(pause.get(0)).isGreaterThanOrEqualTo(95);
        assertThat(pause.get(1)).isGreaterThanOrEqualTo(195);
        assertThat(pause.get(2)).isGreaterThanOrEqualTo(395);
    }

    @Test
    void unErroreDiversoDalTimeoutNonVieneRiprovato() {
        servizio.reimposta(0);
        assertThatThrownBy(() -> conAspect.previsione("")).isInstanceOf(IllegalArgumentException.class);
        assertThat(servizio.chiamate()).isEqualTo(1);

        servizio.reimposta(0);
        assertThatThrownBy(() -> conRetryable.previsione("")).isInstanceOf(IllegalArgumentException.class);
        assertThat(servizio.chiamate()).isEqualTo(1);
    }
}
