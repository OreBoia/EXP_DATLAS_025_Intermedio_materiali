package com.negozio.buoni.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.negozio.buoni.RegolaViolataException;
import com.negozio.buoni.StatoBuono;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

// Regole di business senza avviare Spring: la data di oggi è un parametro
class BuonoTest {

    private final LocalDate emissione = LocalDate.of(2026, 11, 30);
    private final LocalDate scadenza = LocalDate.of(2027, 11, 30);

    @ParameterizedTest
    @ValueSource(strings = {"10", "10.00", "500"})
    void siEmetteTraDieciECinquecentoEuro(String importo) {
        var buono = Buono.emetti(Importo.di(importo), emissione);

        assertThat(buono.saldo()).isEqualTo(Importo.di(importo));
        assertThat(buono.scadenza()).isEqualTo(scadenza);
        assertThat(buono.stato(emissione)).isEqualTo(StatoBuono.ATTIVO);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "9.99", "500.01"})
    void fuoriDaiLimitiNonSiEmette(String importo) {
        assertThatThrownBy(() -> Buono.emetti(Importo.di(importo), emissione))
                .isInstanceOf(RegolaViolataException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "10.001"})
    void unImportoNonValidoNonEsiste(String importo) {
        assertThatThrownBy(() -> Importo.di(importo)).isInstanceOf(RegolaViolataException.class);
    }

    @Test
    void importoEImmutabile() {
        var cinquanta = Importo.di("50");

        assertThat(cinquanta.meno(Importo.di("20"))).isEqualTo(Importo.di("30"));
        assertThat(cinquanta).isEqualTo(Importo.di("50.00"));
    }

    @Test
    void laSpesaRiduceIlSaldo() {
        var buono = Buono.emetti(Importo.di("50"), emissione);

        buono.spendi(Importo.di("20.50"), emissione);

        assertThat(buono.saldo()).isEqualTo(Importo.di("29.50"));
        assertThat(buono.stato(emissione)).isEqualTo(StatoBuono.ATTIVO);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "50.01"})
    void spesaNullaOSuperioreAlSaldoRifiutata(String spesa) {
        var buono = Buono.emetti(Importo.di("50"), emissione);

        assertThatThrownBy(() -> buono.spendi(Importo.di(spesa), emissione))
                .isInstanceOf(RegolaViolataException.class);
        assertThat(buono.saldo()).isEqualTo(Importo.di("50"));
    }

    @Test
    void aSaldoZeroIlBuonoEEsauritoENonSiUsaPiu() {
        var buono = Buono.emetti(Importo.di("50"), emissione);

        buono.spendi(Importo.di("50"), emissione);

        assertThat(buono.stato(emissione)).isEqualTo(StatoBuono.ESAURITO);
        assertThatThrownBy(() -> buono.spendi(Importo.di("0.01"), emissione))
                .isInstanceOf(RegolaViolataException.class);
    }

    @Test
    void ilGiornoDiScadenzaEAncoraValido() {
        var buono = Buono.emetti(Importo.di("50"), emissione);

        buono.spendi(Importo.di("10"), scadenza);

        assertThat(buono.stato(scadenza)).isEqualTo(StatoBuono.ATTIVO);
    }

    @Test
    void daScadutoNonSiUsa() {
        var buono = Buono.emetti(Importo.di("50"), emissione);
        var giornoDopo = scadenza.plusDays(1);

        assertThatThrownBy(() -> buono.spendi(Importo.di("10"), giornoDopo))
                .isInstanceOf(RegolaViolataException.class)
                .hasMessageContaining("scaduto");
        assertThat(buono.stato(giornoDopo)).isEqualTo(StatoBuono.SCADUTO);
        assertThat(buono.saldo()).isEqualTo(Importo.di("50"));
    }
}
