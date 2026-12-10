package com.shopflow.clientmicroservizi;

import static com.shopflow.clientmicroservizi.Inoltro.inoltra;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

// GET /api/articoli/{sku}/giacenza qui → stessa chiamata su inventory-service (trovato su Eureka)
@RestController
@RequestMapping("/api/articoli")
class ArticoliProxyController {

    private final RestClient magazzino;

    ArticoliProxyController(@Qualifier("magazzino") RestClient magazzino) {
        this.magazzino = magazzino;
    }

    @GetMapping("/{sku}/giacenza")
    ResponseEntity<?> giacenza(@PathVariable String sku) {
        return inoltra(magazzino.get()
                .uri("/api/articoli/{sku}/giacenza", sku));
    }
}
