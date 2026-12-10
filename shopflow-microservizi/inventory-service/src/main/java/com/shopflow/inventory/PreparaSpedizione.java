package com.shopflow.inventory;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// MG6: nel monolite questo metodo ascoltava OrdineConfermato con @TransactionalEventListener.
// Un evento applicativo NON esce dal processo: finché non c'è un broker (MG7) nessuno chiama registra(),
// e le spedizioni restano da collegare. Il metodo resta pronto (e idempotente) per il listener Kafka.
@Component
class PreparaSpedizione {

    private static final Logger log = LoggerFactory.getLogger(PreparaSpedizione.class);

    private final SpedizioneJpaRepository spedizioni;

    PreparaSpedizione(SpedizioneJpaRepository spedizioni) {
        this.spedizioni = spedizioni;
    }

    @Transactional
    void registra(UUID ordineId, Instant confermatoIl) {
        // Consegna "almeno una volta": chi ascolta deve essere idempotente
        if (spedizioni.existsById(ordineId)) {
            log.info("spedizione per l'ordine {} già registrata: messaggio ignorato", ordineId);
            return;
        }
        spedizioni.save(new SpedizioneEntity(ordineId, confermatoIl));
    }
}

@Entity
@Table(name = "spedizioni_da_preparare")
class SpedizioneEntity {

    @Id
    private UUID ordineId;
    private Instant confermatoIl;

    protected SpedizioneEntity() {}

    SpedizioneEntity(UUID ordineId, Instant confermatoIl) {
        this.ordineId = ordineId;
        this.confermatoIl = confermatoIl;
    }
}

interface SpedizioneJpaRepository extends JpaRepository<SpedizioneEntity, UUID> {}
