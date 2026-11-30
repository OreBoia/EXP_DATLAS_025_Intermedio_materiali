package com.cinema.persistenza;

import com.cinema.dominio.Prenotazione;
import com.cinema.dominio.StatoPrenotazione;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "prenotazioni")
class PrenotazioneEntity {

    @Id
    private UUID id;

    @Column(name = "spettacolo_id")
    private Long spettacoloId;

    private String cliente;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "prenotazioni_posti", joinColumns = @JoinColumn(name = "prenotazione_id"))
    @Column(name = "posto")
    private Set<Integer> posti = new LinkedHashSet<>();

    @Enumerated(EnumType.STRING)
    private StatoPrenotazione stato;

    private BigDecimal totale;

    protected PrenotazioneEntity() {
    }

    static PrenotazioneEntity da(Prenotazione p) {
        var entity = new PrenotazioneEntity();
        entity.id = p.id();
        entity.spettacoloId = p.spettacoloId();
        entity.cliente = p.cliente();
        entity.posti = new LinkedHashSet<>(p.posti());     // Hibernate vuole una collezione modificabile
        entity.stato = p.stato();
        entity.totale = p.totale();
        return entity;
    }

    Prenotazione inDominio() {
        return new Prenotazione(id, spettacoloId, cliente, posti, stato, totale);
    }
}
