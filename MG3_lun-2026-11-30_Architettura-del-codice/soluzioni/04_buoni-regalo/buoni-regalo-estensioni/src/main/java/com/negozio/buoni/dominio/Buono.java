package com.negozio.buoni.dominio;

import com.negozio.buoni.BuonoId;
import com.negozio.buoni.RegolaViolataException;
import com.negozio.buoni.StatoBuono;
import java.time.LocalDate;

// ENTITÀ e radice dell'aggregato: tutte le regole passano di qui
public class Buono {

    private static final Importo MINIMO = Importo.di("10");
    private static final Importo MASSIMO = Importo.di("500");
    private static final int MESI_DI_VALIDITA = 12;

    private final BuonoId id;
    private final LocalDate scadenza;
    private Importo saldo;                       // cambia solo con spendi()

    private Buono(BuonoId id, Importo saldo, LocalDate scadenza) {
        this.id = id;
        this.saldo = saldo;
        this.scadenza = scadenza;
    }

    public static Buono emetti(Importo importo, LocalDate oggi) {
        if (importo.minoreDi(MINIMO) || importo.maggioreDi(MASSIMO)) {
            throw new RegolaViolataException("un buono si emette con un importo tra 10 e 500 euro");
        }
        return new Buono(BuonoId.nuovo(), importo, oggi.plusMonths(MESI_DI_VALIDITA));
    }

    // Solo per gli adattatori del repository: ricrea un buono già esistente, senza le regole di emissione
    public static Buono ricostruisci(BuonoId id, Importo saldo, LocalDate scadenza) {
        return new Buono(id, saldo, scadenza);
    }

    public void spendi(Importo spesa, LocalDate oggi) {
        if (scadutoIl(oggi)) {
            throw new RegolaViolataException("il buono è scaduto");
        }
        if (spesa.zero()) {
            throw new RegolaViolataException("si può spendere solo un importo positivo");
        }
        if (spesa.maggioreDi(saldo)) {
            throw new RegolaViolataException("saldo insufficiente");
        }
        saldo = saldo.meno(spesa);
    }

    public StatoBuono stato(LocalDate oggi) {
        if (esaurito()) {
            return StatoBuono.ESAURITO;
        }
        return scadutoIl(oggi) ? StatoBuono.SCADUTO : StatoBuono.ATTIVO;
    }

    public boolean esaurito() {
        return saldo.zero();
    }

    private boolean scadutoIl(LocalDate giorno) {
        return giorno.isAfter(scadenza);         // il giorno di scadenza è ancora valido
    }

    public BuonoId id() {
        return id;
    }

    public Importo saldo() {
        return saldo;
    }

    public LocalDate scadenza() {
        return scadenza;
    }
}
