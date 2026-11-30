package com.negozio.buoni.dominio;

import com.negozio.buoni.BuonoId;
import java.util.Optional;

// PORTA in uscita: ciò che serve al dominio, detto con i suoi termini
public interface BuonoRepository {

    Optional<Buono> trova(BuonoId id);

    void salva(Buono buono);
}
