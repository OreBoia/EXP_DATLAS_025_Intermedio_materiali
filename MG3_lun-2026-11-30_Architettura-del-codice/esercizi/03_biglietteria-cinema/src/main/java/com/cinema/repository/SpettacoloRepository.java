package com.cinema.repository;

import com.cinema.dominio.Spettacolo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpettacoloRepository extends JpaRepository<Spettacolo, Long> {
}
