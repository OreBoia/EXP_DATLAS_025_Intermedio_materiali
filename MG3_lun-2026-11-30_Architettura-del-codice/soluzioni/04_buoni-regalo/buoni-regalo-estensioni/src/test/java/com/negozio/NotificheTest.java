package com.negozio;

import static org.assertj.core.api.Assertions.assertThat;

import com.negozio.buoni.BuonoEsaurito;
import com.negozio.buoni.GestioneBuoni;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

@SpringBootTest
@RecordApplicationEvents
@ExtendWith(OutputCaptureExtension.class)
class NotificheTest {

    @Autowired GestioneBuoni buoni;
    @Autowired ApplicationEvents eventi;

    @Test
    void lEventoParteSoloQuandoIlSaldoArrivaAZero(CapturedOutput log) {
        var id = buoni.emetti(new BigDecimal("30"));

        buoni.spendi(id, new BigDecimal("10"));
        assertThat(eventi.stream(BuonoEsaurito.class)).isEmpty();

        buoni.spendi(id, new BigDecimal("20"));
        assertThat(eventi.stream(BuonoEsaurito.class)).containsExactly(new BuonoEsaurito(id));
        assertThat(log).contains("Il buono " + id.valore() + " è esaurito");
    }
}
