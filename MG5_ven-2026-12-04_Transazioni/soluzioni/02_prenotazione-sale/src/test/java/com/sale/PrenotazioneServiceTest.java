package com.sale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * I tre test che lo studente scrive: sulla versione difettosa falliscono tutti e tre,
 * su quella corretta sono verdi. Per provarlo basta sostituire il tipo del campo "servizio"
 * con PrenotazioneServiceDifettoso.
 */
@SpringBootTest   // niente @Transactional: servono commit e rollback veri
class PrenotazioneServiceTest {

    static final LocalDate LUNEDI = LocalDate.of(2026, 12, 7);

    @Autowired PrenotazioneService servizio;
    @Autowired PrenotazioneRepository prenotazioni;
    @Autowired JdbcClient jdbc;
    @MockitoBean Pagamenti pagamenti;

    @AfterEach
    void pulisci() {
        jdbc.sql("delete from prenotazione").update();
    }

    @Test   // difetto 1: self-invocation
    void serieConUnGiornoOccupatoNonLasciaPrenotazioniParziali() {
        prenotazioni.save(new Prenotazione("Blu", "Luca", LUNEDI.plusWeeks(2)));   // terza settimana occupata

        assertThatThrownBy(() -> servizio.prenotaOgniSettimana("Blu", "Anna", LUNEDI, 3))
                .isInstanceOf(SalaOccupataException.class);

        assertThat(prenotazioniDi("Anna")).isZero();   // con il difetto: 2
    }

    @Test   // difetto 2: eccezione controllata
    void caparraRifiutataAnnullaLaPrenotazione() throws Exception {
        doThrow(new CaparraRifiutataException("Anna"))
                .when(pagamenti).addebitaCaparra(anyString(), any());

        assertThatThrownBy(() -> servizio.prenotaConCaparra("Blu", "Anna", LUNEDI, new BigDecimal("50")))
                .isInstanceOf(CaparraRifiutataException.class);

        assertThat(prenotazioniDi("Anna")).isZero();   // con il difetto: 1
    }

    @Test   // difetto 3: @Transactional su un metodo private
    void spostamentoVieneSalvato() {
        var id = prenotazioni.save(new Prenotazione("Blu", "Anna", LUNEDI)).getId();

        servizio.sposta(id, LUNEDI.plusDays(1));

        assertThat(giornoDi(id)).isEqualTo(LUNEDI.plusDays(1));   // con il difetto: resta LUNEDI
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
