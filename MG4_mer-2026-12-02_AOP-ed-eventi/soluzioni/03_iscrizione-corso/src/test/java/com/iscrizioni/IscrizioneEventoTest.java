package com.iscrizioni;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// Niente @Transactional sul test: farebbe rollback alla fine e il listener AFTER_COMMIT non partirebbe mai
@SpringBootTest
class IscrizioneEventoTest {

    @MockitoBean InvioEmail email;
    @MockitoBean Contabilita contabilita;
    @Autowired IscrizioneService servizio;
    @Autowired IscrizioneRepository iscrizioni;

    @BeforeEach
    void svuota() {
        iscrizioni.deleteAll();
    }

    @Test
    void iscrizioneRiuscitaInviaLEmail() {
        servizio.iscrivi("anna@example.com", "Spring");

        assertThat(iscrizioni.count()).isEqualTo(1);
        verify(email).invia("anna@example.com", "Benvenuto al corso Spring");
    }

    @Test
    void transazioneFallitaNonInviaLEmail() {
        doThrow(new IllegalStateException("contabilità non disponibile"))
                .when(contabilita).registraQuota(any());

        assertThatThrownBy(() -> servizio.iscrivi("luca@example.com", "Spring"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(iscrizioni.count()).isZero();   // rollback: l'iscrizione non esiste
        verifyNoInteractions(email);               // l'evento era stato pubblicato, ma il listener non è partito
    }
}
