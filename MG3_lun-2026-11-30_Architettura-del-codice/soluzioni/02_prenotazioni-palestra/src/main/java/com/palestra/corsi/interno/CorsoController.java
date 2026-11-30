package com.palestra.corsi.interno;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/corsi")
class CorsoController {

    record CorsoRisposta(String id, String nome, int postiLiberi) {
    }

    record RichiestaIscrizione(String socioId) {
    }

    private final CorsoArchivio corsi;
    private final IscrizioneService iscrizioni;

    CorsoController(CorsoArchivio corsi, IscrizioneService iscrizioni) {
        this.corsi = corsi;
        this.iscrizioni = iscrizioni;
    }

    @GetMapping
    List<CorsoRisposta> elenco() {
        return corsi.tutti().stream().map(c -> new CorsoRisposta(c.id(), c.nome(), c.postiLiberi())).toList();
    }

    @PostMapping("/{corsoId}/iscrizioni")
    @ResponseStatus(HttpStatus.CREATED)
    void iscrivi(@PathVariable String corsoId, @RequestBody RichiestaIscrizione richiesta) {
        iscrizioni.iscrivi(corsoId, richiesta.socioId());
    }
}
