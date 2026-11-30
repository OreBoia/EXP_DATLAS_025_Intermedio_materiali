package com.negozio.buoni.interno;

import com.negozio.buoni.BuonoId;
import com.negozio.buoni.dominio.Buono;
import com.negozio.buoni.dominio.BuonoRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

// ADATTATORE in uscita. Conserva e restituisce COPIE, come un database:
// se il servizio dimentica salva(), la modifica si perde e un test se ne accorge
@Repository
class BuonoInMemoriaAdapter implements BuonoRepository {

    private final Map<BuonoId, Buono> archivio = new ConcurrentHashMap<>();

    @Override
    public Optional<Buono> trova(BuonoId id) {
        return Optional.ofNullable(archivio.get(id)).map(BuonoInMemoriaAdapter::copia);
    }

    @Override
    public void salva(Buono buono) {
        archivio.put(buono.id(), copia(buono));
    }

    private static Buono copia(Buono b) {
        return Buono.ricostruisci(b.id(), b.saldo(), b.scadenza());
    }
}
