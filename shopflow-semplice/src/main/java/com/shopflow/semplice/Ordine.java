package com.shopflow.semplice;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "ordini")
class Ordine {

    @Id
    private UUID id;
    private String idCliente;

    @ElementCollection
    @CollectionTable(name = "righe_ordine", joinColumns = @JoinColumn(name = "ordine_id"))
    private List<RigaOrdine> righe;

    private BigDecimal totale;

    protected Ordine() {}

    Ordine(UUID id, String idCliente, List<RigaOrdine> righe) {
        this.id = id;
        this.idCliente = idCliente;
        this.righe = List.copyOf(righe);
        this.totale = righe.stream()
                .map(RigaOrdine::subtotale)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    UUID id() { return id; }
}
