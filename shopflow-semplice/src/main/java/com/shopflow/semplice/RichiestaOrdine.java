package com.shopflow.semplice;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

// Stesso corpo JSON di POST /api/ordini in shopflow-microservizi
record RichiestaOrdine(@NotBlank String idCliente, @NotEmpty List<@Valid Riga> righe) {

    record Riga(@NotBlank String sku, @Positive int quantita, @NotNull @Valid Denaro prezzo) {}

    RichiestaOrdine {
        righe = righe == null ? List.of() : List.copyOf(righe);
    }
}
