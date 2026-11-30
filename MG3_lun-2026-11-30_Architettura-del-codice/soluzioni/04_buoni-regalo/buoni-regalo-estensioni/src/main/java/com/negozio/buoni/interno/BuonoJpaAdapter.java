package com.negozio.buoni.interno;

import com.negozio.buoni.BuonoId;
import com.negozio.buoni.dominio.Buono;
import com.negozio.buoni.dominio.BuonoRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

// ADATTATORE in uscita con Spring Data JPA: stessa porta, dominio invariato
@Repository
class BuonoJpaAdapter implements BuonoRepository {

    private final BuonoJpaRepository jpa;

    BuonoJpaAdapter(BuonoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Buono> trova(BuonoId id) {
        return jpa.findById(id.valore()).map(BuonoEntity::inDominio);
    }

    @Override
    public void salva(Buono buono) {
        jpa.save(BuonoEntity.da(buono));
    }
}
