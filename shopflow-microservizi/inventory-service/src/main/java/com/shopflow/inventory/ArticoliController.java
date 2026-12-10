package com.shopflow.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// MG6: adattatore in ENTRATA davanti al magazzino. Percorsi e codici di risposta sono il contratto con
// order-service: 204/200, 404 articolo sconosciuto, 409 SOLO stock insufficiente, 503 riprovare più tardi
@RestController
@RequestMapping("/api/articoli")
class ArticoliController {

    private final ScaricoConRetry scarico;
    private final ArticoloJpaRepository articoli;

    ArticoliController(ScaricoConRetry scarico, ArticoloJpaRepository articoli) {
        this.scarico = scarico;
        this.articoli = articoli;
    }

    @PostMapping("/{sku}/scarico")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void scarica(@PathVariable String sku, @Valid @RequestBody RichiestaScarico richiesta) {
        scarico.scarica(sku, richiesta.quantita());
    }

    @GetMapping("/{sku}/giacenza")
    Giacenza giacenza(@PathVariable String sku) {
        return articoli.findById(sku)
                .map(a -> new Giacenza(a.giacenza()))
                .orElseThrow(() -> new ArticoloSconosciutoException(sku));
    }

    @ExceptionHandler
    ProblemDetail stock(StockInsufficienteException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail sconosciuto(ArticoloSconosciutoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // Tentativi sul @Version esauriti: errore transitorio, NON 409 (che per il chiamante vuol dire "manca la merce")
    @ExceptionHandler
    ProblemDetail conflittoDiScrittura(ObjectOptimisticLockingFailureException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "articolo modificato da altre richieste, riprovare");
    }

    record RichiestaScarico(@Positive int quantita) {}         // una quantità negativa AUMENTEREBBE la giacenza

    record Giacenza(int quantita) {}
}
