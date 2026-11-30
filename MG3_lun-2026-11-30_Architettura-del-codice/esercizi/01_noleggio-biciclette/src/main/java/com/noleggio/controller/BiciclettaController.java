package com.noleggio.controller;

import com.noleggio.modello.Bicicletta;
import com.noleggio.repository.BiciclettaRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BiciclettaController {

    private final BiciclettaRepository biciclette;

    BiciclettaController(BiciclettaRepository biciclette) {
        this.biciclette = biciclette;
    }

    @GetMapping("/biciclette/disponibili")
    List<Bicicletta> disponibili() {
        return biciclette.tutte().stream().filter(Bicicletta::disponibile).toList();
    }
}
