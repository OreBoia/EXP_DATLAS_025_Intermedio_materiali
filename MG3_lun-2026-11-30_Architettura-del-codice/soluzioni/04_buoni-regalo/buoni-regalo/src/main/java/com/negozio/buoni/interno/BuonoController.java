package com.negozio.buoni.interno;

import com.negozio.buoni.BuonoId;
import com.negozio.buoni.DettaglioBuono;
import com.negozio.buoni.GestioneBuoni;
import com.negozio.buoni.StatoBuono;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// ADATTATORE in ingresso: traduce HTTP in chiamate alla porta
@RestController
@RequestMapping("/buoni")
class BuonoController {

    record RichiestaImporto(BigDecimal importo) {
    }

    record Risposta(UUID id, BigDecimal saldo, LocalDate scadenza, StatoBuono stato) {

        static Risposta da(DettaglioBuono d) {
            return new Risposta(d.id().valore(), d.saldo(), d.scadenza(), d.stato());
        }
    }

    private final GestioneBuoni buoni;

    BuonoController(GestioneBuoni buoni) {
        this.buoni = buoni;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Risposta emetti(@RequestBody RichiestaImporto richiesta) {
        var id = buoni.emetti(richiesta.importo());
        return Risposta.da(buoni.dettaglio(id));
    }

    @PostMapping("/{id}/spese")
    Risposta spendi(@PathVariable UUID id, @RequestBody RichiestaImporto richiesta) {
        return Risposta.da(buoni.spendi(new BuonoId(id), richiesta.importo()));
    }

    @GetMapping("/{id}")
    Risposta dettaglio(@PathVariable UUID id) {
        return Risposta.da(buoni.dettaglio(new BuonoId(id)));
    }
}
