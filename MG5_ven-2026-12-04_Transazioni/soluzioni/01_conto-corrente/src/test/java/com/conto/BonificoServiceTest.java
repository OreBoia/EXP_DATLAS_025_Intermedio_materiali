package com.conto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

// Niente @Transactional sul test: il servizio si unirebbe alla transazione del test
// e il rollback vero non avverrebbe mai durante il test.
@SpringBootTest
class BonificoServiceTest {

    @Autowired BonificoService bonifici;
    @Autowired ContoRepository conti;
    @Autowired JdbcClient jdbc;

    @BeforeEach
    void preparaConti() {
        conti.save(new Conto("IT-001", "Anna", new BigDecimal("100.00"), false));
        conti.save(new Conto("IT-002", "Luca", new BigDecimal("50.00"), false));
        conti.save(new Conto("IT-003", "Marta", new BigDecimal("0.00"), true));   // bloccato
    }

    @AfterEach
    void pulisci() {   // nessun rollback automatico: si ripulisce a mano
        jdbc.sql("delete from conto").update();
    }

    @Test
    void bonificoRiuscitoSpostaIlDenaro() {
        bonifici.esegui("IT-001", "IT-002", new BigDecimal("30.00"));

        assertThat(saldo("IT-001")).isEqualByComparingTo("70.00");
        assertThat(saldo("IT-002")).isEqualByComparingTo("80.00");
    }

    @Test
    void accreditoFallitoAnnullaAncheLAddebito() {
        assertThatThrownBy(() -> bonifici.esegui("IT-001", "IT-003", new BigDecimal("30.00")))
                .isInstanceOf(ContoBloccatoException.class);

        // Query diretta sul database: l'addebito era stato salvato, ma il rollback lo ha annullato
        assertThat(saldo("IT-001")).isEqualByComparingTo("100.00");
        assertThat(saldo("IT-003")).isEqualByComparingTo("0.00");
    }

    @Test
    void contoDiDestinazioneInesistenteAnnullaLAddebito() {
        assertThatThrownBy(() -> bonifici.esegui("IT-001", "IT-999", new BigDecimal("30.00")))
                .isInstanceOf(ContoInesistenteException.class);

        assertThat(saldo("IT-001")).isEqualByComparingTo("100.00");
    }

    private BigDecimal saldo(String numero) {
        return jdbc.sql("select saldo from conto where numero = ?")
                .param(numero)
                .query(BigDecimal.class)
                .single();
    }
}
