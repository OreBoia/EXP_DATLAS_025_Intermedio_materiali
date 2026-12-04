package com.sale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Per il docente: questi test descrivono il comportamento SBAGLIATO della versione di partenza,
 * per mostrare in aula cosa succede con ciascun difetto. Sono verdi perché affermano il difetto.
 */
@SpringBootTest
class PrenotazioneServiceDifettosoTest {

    static final LocalDate LUNEDI = LocalDate.of(2026, 12, 7);

    @Autowired PrenotazioneServiceDifettoso servizio;
    @Autowired PrenotazioneRepository prenotazioni;
    @Autowired JdbcClient jdbc;
    @MockitoBean Pagamenti pagamenti;

    @AfterEach
    void pulisci() {
        jdbc.sql("delete from prenotazione").update();
    }

    @Test
    void difetto1_restanoLePrenotazioniDeiPrimiDueGiorni() {
        prenotazioni.save(new Prenotazione("Blu", "Luca", LUNEDI.plusWeeks(2)));

        assertThatThrownBy(() -> servizio.prenotaOgniSettimana("Blu", "Anna", LUNEDI, 3))
                .isInstanceOf(SalaOccupataException.class);

        assertThat(prenotazioniDi("Anna")).isEqualTo(2);
    }

    @Test
    void difetto2_restaUnaPrenotazioneSenzaCaparra() throws Exception {
        var transazioneAttiva = new AtomicBoolean();
        doAnswer(invocazione -> {
            // lo strumento delle slide: qui il proxy c'è, la transazione è aperta...
            transazioneAttiva.set(TransactionSynchronizationManager.isActualTransactionActive());
            throw new CaparraRifiutataException("Anna");
        }).when(pagamenti).addebitaCaparra(anyString(), any());

        assertThatThrownBy(() -> servizio.prenotaConCaparra("Blu", "Anna", LUNEDI, new BigDecimal("50")))
                .isInstanceOf(CaparraRifiutataException.class);

        assertThat(transazioneAttiva).isTrue();
        assertThat(prenotazioniDi("Anna")).isEqualTo(1);   // ...ma con un'eccezione controllata va in commit
    }

    @Test
    void difetto3_loSpostamentoSiPerdeInSilenzio() {
        var id = prenotazioni.save(new Prenotazione("Blu", "Anna", LUNEDI)).getId();

        servizio.sposta(id, LUNEDI.plusDays(1));   // nessuna eccezione

        assertThat(giornoDi(id)).isEqualTo(LUNEDI);
    }

    private long prenotazioniDi(String cliente) {
        return jdbc.sql("select count(*) from prenotazione where cliente = ?")
                .param(cliente).query(Long.class).single();
    }

    private LocalDate giornoDi(Long id) {
        return jdbc.sql("select giorno from prenotazione where id = ?")
                .param(id).query(LocalDate.class).single();
    }
}
