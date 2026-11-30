package com.negozio.buoni.interno;

import com.negozio.buoni.BuonoId;
import com.negozio.buoni.dominio.Buono;
import com.negozio.buoni.dominio.Importo;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

// Il modello del database è separato dal modello di dominio
@Entity
@Table(name = "buoni")
class BuonoEntity {

    @Id
    private UUID id;

    private BigDecimal saldo;

    private LocalDate scadenza;

    protected BuonoEntity() {
    }

    static BuonoEntity da(Buono buono) {
        var entity = new BuonoEntity();
        entity.id = buono.id().valore();
        entity.saldo = buono.saldo().valore();
        entity.scadenza = buono.scadenza();
        return entity;
    }

    Buono inDominio() {
        return Buono.ricostruisci(new BuonoId(id), new Importo(saldo), scadenza);
    }
}
