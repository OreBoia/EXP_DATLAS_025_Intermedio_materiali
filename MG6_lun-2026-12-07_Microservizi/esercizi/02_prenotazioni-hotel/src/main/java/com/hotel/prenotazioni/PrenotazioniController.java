package com.hotel.prenotazioni;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/prenotazioni")
public class PrenotazioniController {

    private final PrenotazioniService servizio;

    public PrenotazioniController(PrenotazioniService servizio) {
        this.servizio = servizio;
    }

    @PostMapping
    public ResponseEntity<Void> prenota(@RequestBody NuovaPrenotazione nuova) {
        Prenotazione creata = servizio.prenota(nuova);
        return ResponseEntity.created(URI.create("/prenotazioni/" + creata.getId())).build();
    }

    @ExceptionHandler(PrenotazioneNonAmmessaException.class)
    public ResponseEntity<String> conflitto(PrenotazioneNonAmmessaException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> richiestaNonValida(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}
