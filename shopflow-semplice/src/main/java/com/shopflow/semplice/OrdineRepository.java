package com.shopflow.semplice;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrdineRepository extends JpaRepository<Ordine, UUID> {}
