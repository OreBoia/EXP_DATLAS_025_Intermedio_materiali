package com.shopflow.clientmicroservizi;

import static com.shopflow.clientmicroservizi.Inoltro.inoltra;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

// POST /api/ordini qui → POST /api/ordini su order-service (trovato su Eureka)
@RestController
@RequestMapping("/api/ordini")
class OrdiniProxyController {

    private final RestClient ordini;

    OrdiniProxyController(@Qualifier("ordini") RestClient ordini) {
        this.ordini = ordini;
    }

    @PostMapping
    ResponseEntity<?> crea(@RequestBody String richiesta) {
        return inoltra(ordini.post()
                .uri("/api/ordini")
                .contentType(MediaType.APPLICATION_JSON)
                .body(richiesta));
    }
}
