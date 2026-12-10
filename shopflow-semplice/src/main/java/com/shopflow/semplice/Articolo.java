package com.shopflow.semplice;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Un articolo di magazzino. La giacenza è nella stessa applicazione: lo scarico non passa dalla rete
@Entity
@Table(name = "articoli")
class Articolo {

    @Id
    private String sku;
    private String descrizione;
    private int giacenza;

    protected Articolo() {}

    Articolo(String sku, String descrizione, int giacenza) {
        this.sku = sku;
        this.descrizione = descrizione;
        this.giacenza = giacenza;
    }

    // Scarico: se la giacenza non basta lancia un'eccezione. Nessun save(): il dirty checking scrive al commit
    void scarica(int quantita) {
        if (giacenza < quantita) throw new StockInsufficienteException(sku);
        giacenza -= quantita;
    }

    String sku() { return sku; }
    String descrizione() { return descrizione; }
    int giacenza() { return giacenza; }
}
