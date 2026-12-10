package com.shopflow.ordini.interno;

import com.shopflow.ordini.CreaOrdine;
import com.shopflow.ordini.OrdineId;
import com.shopflow.ordini.RichiestaOrdine;
import com.shopflow.pagamenti.PagamentoRifiutatoException;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// MG3: adattatore in ingresso, traduce HTTP in una chiamata alla porta
// MG2: due versioni dello stesso endpoint, lette dall'header X-API-Version (vedi WebConfig)
@RestController
@RequestMapping("/api/ordini")
class OrdineController {

    private final CreaOrdine creaOrdine;                 // dipende dalla porta
    private final OrdineQueryService servizio;

    OrdineController(CreaOrdine creaOrdine, OrdineQueryService servizio) {
        this.creaOrdine = creaOrdine;
        this.servizio = servizio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OrdineId crea(@Valid @RequestBody RichiestaOrdine richiesta) throws PagamentoRifiutatoException {
        return creaOrdine.esegui(richiesta);
    }

    @GetMapping(path = "/{id}", version = "1.0")
    ResponseEntity<OrdineV1> dettaglioV1(@PathVariable UUID id) {
        return ResponseEntity.of(servizio.v1(new OrdineId(id)));
    }

    @GetMapping(path = "/{id}", version = "2.0")
    ResponseEntity<OrdineV2> dettaglioV2(@PathVariable UUID id) {
        return ResponseEntity.of(servizio.v2(new OrdineId(id)));
    }
}
