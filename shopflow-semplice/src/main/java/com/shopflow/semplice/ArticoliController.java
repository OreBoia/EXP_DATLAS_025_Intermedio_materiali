package com.shopflow.semplice;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Stesso percorso di inventory-service: GET /api/articoli/{sku}/giacenza
@RestController
@RequestMapping("/api/articoli")
class ArticoliController {

    private final ArticoloRepository articoli;

    ArticoliController(ArticoloRepository articoli) {
        this.articoli = articoli;
    }

    @GetMapping("/{sku}/giacenza")
    Giacenza giacenza(@PathVariable String sku) {
        return articoli.findById(sku)
                .map(a -> new Giacenza(a.giacenza()))
                .orElseThrow(() -> new ArticoloSconosciutoException(sku));
    }

    record Giacenza(int quantita) {}
}
