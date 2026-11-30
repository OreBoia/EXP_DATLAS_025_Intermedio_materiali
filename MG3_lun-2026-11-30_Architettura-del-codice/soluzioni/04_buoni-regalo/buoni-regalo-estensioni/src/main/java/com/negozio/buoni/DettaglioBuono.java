package com.negozio.buoni;

import java.math.BigDecimal;
import java.time.LocalDate;

// Fotografia di un buono per chi sta fuori dal modulo: l'aggregato non esce
public record DettaglioBuono(BuonoId id, BigDecimal saldo, LocalDate scadenza, StatoBuono stato) {
}
