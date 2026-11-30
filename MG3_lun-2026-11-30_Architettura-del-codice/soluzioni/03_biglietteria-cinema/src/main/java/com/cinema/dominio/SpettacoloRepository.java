package com.cinema.dominio;

import java.util.Optional;

// PORTA in uscita: ciò che serve al dominio, detto con i suoi termini
public interface SpettacoloRepository {

    Optional<Spettacolo> trova(Long id);
}
