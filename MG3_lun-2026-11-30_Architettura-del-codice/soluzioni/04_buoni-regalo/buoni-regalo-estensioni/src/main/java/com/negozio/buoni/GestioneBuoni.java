package com.negozio.buoni;

import java.math.BigDecimal;

// PORTA in ingresso: i casi d'uso che il mondo esterno può chiamare
public interface GestioneBuoni {

    BuonoId emetti(BigDecimal importo);

    DettaglioBuono spendi(BuonoId id, BigDecimal importo);

    DettaglioBuono dettaglio(BuonoId id);
}
