package com.cinema.persistenza;

import com.cinema.dominio.Spettacolo;
import com.cinema.dominio.SpettacoloRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

// ADATTATORE in uscita: implementa la porta con Spring Data JPA
@Repository
class SpettacoloJpaAdapter implements SpettacoloRepository {

    private final SpettacoloJpaRepository jpa;

    SpettacoloJpaAdapter(SpettacoloJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Spettacolo> trova(Long id) {
        return jpa.findById(id).map(SpettacoloEntity::inDominio);
    }
}
