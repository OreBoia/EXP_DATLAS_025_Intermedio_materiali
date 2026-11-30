package com.negozio.buoni.interno;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface BuonoJpaRepository extends JpaRepository<BuonoEntity, UUID> {
}
