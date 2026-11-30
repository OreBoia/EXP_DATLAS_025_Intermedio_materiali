package com.noleggio.controller;

import com.noleggio.service.NoleggioService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/noleggi")
class NoleggioController {

    private final NoleggioService servizio;

    NoleggioController(NoleggioService servizio) {
        this.servizio = servizio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NoleggioRisposta avvia(@RequestBody NuovoNoleggio richiesta) {
        return NoleggioRisposta.da(servizio.avvia(richiesta.biciclettaId(), richiesta.cliente()));
    }

    @PostMapping("/{id}/restituzione")
    NoleggioRisposta restituisci(@PathVariable String id) {
        return NoleggioRisposta.da(servizio.restituisci(id));
    }

    @GetMapping("/{id}")
    NoleggioRisposta dettaglio(@PathVariable String id) {
        return NoleggioRisposta.da(servizio.dettaglio(id));
    }
}
