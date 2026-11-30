package com.negozio.buoni.interno;

import com.negozio.buoni.BuonoEsaurito;
import com.negozio.buoni.BuonoId;
import com.negozio.buoni.BuonoNonTrovatoException;
import com.negozio.buoni.DettaglioBuono;
import com.negozio.buoni.GestioneBuoni;
import com.negozio.buoni.dominio.Buono;
import com.negozio.buoni.dominio.BuonoRepository;
import com.negozio.buoni.dominio.Importo;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

// Caso d'uso: orchestra, non decide. Le regole sono in Buono e Importo
@Service
class BuoniService implements GestioneBuoni {

    private final BuonoRepository buoni;             // la porta, non l'adattatore
    private final Clock orologio;
    private final ApplicationEventPublisher eventi;

    BuoniService(BuonoRepository buoni, Clock orologio, ApplicationEventPublisher eventi) {
        this.buoni = buoni;
        this.orologio = orologio;
        this.eventi = eventi;
    }

    @Override
    public BuonoId emetti(BigDecimal importo) {
        var buono = Buono.emetti(new Importo(importo), oggi());
        buoni.salva(buono);
        return buono.id();
    }

    @Override
    public DettaglioBuono spendi(BuonoId id, BigDecimal importo) {
        var buono = cerca(id);
        buono.spendi(new Importo(importo), oggi());
        buoni.salva(buono);                          // esplicito: vale con qualsiasi adattatore
        if (buono.esaurito()) {
            eventi.publishEvent(new BuonoEsaurito(id));   // buoni non sa chi ascolta
        }
        return fotografia(buono);
    }

    @Override
    public DettaglioBuono dettaglio(BuonoId id) {
        return fotografia(cerca(id));
    }

    private Buono cerca(BuonoId id) {
        return buoni.trova(id).orElseThrow(() -> new BuonoNonTrovatoException(id));
    }

    private DettaglioBuono fotografia(Buono b) {
        return new DettaglioBuono(b.id(), b.saldo().valore(), b.scadenza(), b.stato(oggi()));
    }

    private LocalDate oggi() {
        return LocalDate.now(orologio);
    }
}
