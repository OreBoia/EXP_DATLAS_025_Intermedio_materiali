package com.shopflow.semplice;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ordini")
class OrdineController {

    private final OrdineService servizio;

    OrdineController(OrdineService servizio) {
        this.servizio = servizio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OrdineId crea(@Valid @RequestBody RichiestaOrdine richiesta) {
        return servizio.crea(richiesta);
    }
}
