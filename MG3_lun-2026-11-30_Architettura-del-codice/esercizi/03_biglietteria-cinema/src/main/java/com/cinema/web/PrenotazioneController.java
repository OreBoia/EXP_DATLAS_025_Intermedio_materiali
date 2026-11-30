package com.cinema.web;

import com.cinema.dominio.Prenotazione;
import com.cinema.servizio.PrenotazioneService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/prenotazioni")
class PrenotazioneController {

    record Richiesta(Long spettacoloId, String cliente, List<Integer> posti) {
    }

    record Risposta(UUID id, Long spettacoloId, String cliente, List<Integer> posti, String stato, BigDecimal totale) {

        static Risposta da(Prenotazione p) {
            return new Risposta(p.getId(), p.getSpettacoloId(), p.getCliente(),
                    p.getPosti().stream().sorted().toList(), p.getStato().name(), p.getTotale());
        }
    }

    private final PrenotazioneService servizio;

    PrenotazioneController(PrenotazioneService servizio) {
        this.servizio = servizio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Risposta prenota(@RequestBody Richiesta richiesta) {
        return Risposta.da(servizio.prenota(richiesta.spettacoloId(), richiesta.cliente(), richiesta.posti()));
    }

    @PostMapping("/{id}/annullamento")
    Risposta annulla(@PathVariable UUID id) {
        return Risposta.da(servizio.annulla(id));
    }

    @GetMapping("/{id}")
    Risposta dettaglio(@PathVariable UUID id) {
        return Risposta.da(servizio.trova(id));
    }
}
