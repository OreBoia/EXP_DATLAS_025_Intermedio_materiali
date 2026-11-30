package com.noleggio.controller;

import com.noleggio.modello.Bicicletta;
import com.noleggio.service.BiciclettaService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BiciclettaController {

    private final BiciclettaService servizio;

    BiciclettaController(BiciclettaService servizio) {
        this.servizio = servizio;
    }

    @GetMapping("/biciclette/disponibili")
    List<Bicicletta> disponibili() {
        return servizio.disponibili();
    }
}
