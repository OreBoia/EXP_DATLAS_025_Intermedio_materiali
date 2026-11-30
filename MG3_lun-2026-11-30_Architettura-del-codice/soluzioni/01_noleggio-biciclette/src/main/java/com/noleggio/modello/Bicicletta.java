package com.noleggio.modello;

public record Bicicletta(String id, TipoBicicletta tipo, boolean disponibile) {

    public Bicicletta conDisponibilita(boolean nuova) {
        return new Bicicletta(id, tipo, nuova);
    }
}
