package com.cinema.dominio;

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
public class Prenotazione {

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

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Long getSpettacoloId() {
        return spettacoloId;
    }

    public void setSpettacoloId(Long spettacoloId) {
        this.spettacoloId = spettacoloId;
    }

    public String getCliente() {
        return cliente;
    }

    public void setCliente(String cliente) {
        this.cliente = cliente;
    }

    public Set<Integer> getPosti() {
        return posti;
    }

    public void setPosti(Set<Integer> posti) {
        this.posti = posti;
    }

    public StatoPrenotazione getStato() {
        return stato;
    }

    public void setStato(StatoPrenotazione stato) {
        this.stato = stato;
    }

    public BigDecimal getTotale() {
        return totale;
    }

    public void setTotale(BigDecimal totale) {
        this.totale = totale;
    }
}
