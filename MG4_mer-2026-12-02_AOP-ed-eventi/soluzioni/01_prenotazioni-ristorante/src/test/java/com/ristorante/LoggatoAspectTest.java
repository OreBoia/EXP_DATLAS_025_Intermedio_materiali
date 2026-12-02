package com.ristorante;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.ristorante.prenotazioni.PrenotazioneService;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)   // permette di leggere ciò che viene scritto nel log
class LoggatoAspectTest {

    private static final String FIRMA = "PrenotazioneService.prenota(..)";

    @Autowired PrenotazioneService servizio;   // il bean iniettato è il proxy

    @Test
    void chiamataDaUnAltroBeanVieneRegistrata(CapturedOutput output) {
        servizio.prenota("Rossi", 4);

        assertThat(output).contains(FIRMA, "argomenti=[Rossi, 4]", "durata=");
    }

    @Test
    void autoChiamataNonVieneRegistrata(CapturedOutput output) {
        assertThat(servizio.prenotaDaDentro("Bianchi", 2)).contains("Bianchi");   // il metodo viene eseguito

        assertThat(output).doesNotContain(FIRMA);                                 // ma l'aspect è saltato
    }

    @Test
    void vieneRegistrataAncheSeIlMetodoFallisce(CapturedOutput output) {
        assertThatIllegalArgumentException().isThrownBy(() -> servizio.prenota("Verdi", 0));

        assertThat(output).contains(FIRMA, "argomenti=[Verdi, 0]");
    }
}
