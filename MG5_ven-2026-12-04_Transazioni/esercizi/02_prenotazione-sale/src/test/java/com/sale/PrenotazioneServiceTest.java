package com.sale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest   // niente @Transactional: servono commit e rollback veri
class PrenotazioneServiceTest {

    static final LocalDate LUNEDI = LocalDate.of(2026, 12, 7);

    @Autowired PrenotazioneService servizio;
    @Autowired PrenotazioneRepository prenotazioni;
    @Autowired JdbcClient jdbc;
    @MockitoBean Pagamenti pagamenti;   // di default non fa nulla: la caparra è accettata

    @AfterEach
    void pulisci() {
        jdbc.sql("delete from prenotazione").update();
    }

    @Test
    void serieConTutteLeSettimaneLibere() {
        servizio.prenotaOgniSettimana("Blu", "Anna", LUNEDI, 3);

        assertThat(prenotazioniDi("Anna")).isEqualTo(3);
    }

    @Test
    void prenotazioneConCaparraAccettata() throws Exception {
        servizio.prenotaConCaparra("Blu", "Anna", LUNEDI, new BigDecimal("50"));

        assertThat(prenotazioniDi("Anna")).isEqualTo(1);
    }

    @Test
    void spostamentoSuGiornoOccupatoRifiutato() {
        var id = prenotazioni.save(new Prenotazione("Blu", "Anna", LUNEDI)).getId();
        prenotazioni.save(new Prenotazione("Blu", "Luca", LUNEDI.plusDays(1)));

        assertThatThrownBy(() -> servizio.sposta(id, LUNEDI.plusDays(1)))
                .isInstanceOf(SalaOccupataException.class);
    }

    // TODO: scrivete qui i tre test che mettono in evidenza i tre difetti

    private long prenotazioniDi(String cliente) {
        return jdbc.sql("select count(*) from prenotazione where cliente = ?")
                .param(cliente).query(Long.class).single();
    }
}
