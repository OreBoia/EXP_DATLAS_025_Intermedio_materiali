package com.shopflow.semplice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Stessi codici di shopflow-microservizi: 409 stock insufficiente, 404 articolo sconosciuto (giacenza),
// 400 richiesta non valida. Le risposte sono application/problem+json
@RestControllerAdvice
class ErroriHttp {

    @ExceptionHandler
    ProblemDetail stock(StockInsufficienteException e) {
        var p = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        p.setTitle("Stock insufficiente");
        p.setProperty("sku", e.sku());
        return p;
    }

    @ExceptionHandler
    ProblemDetail sconosciuto(ArticoloSconosciutoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail richiestaNonValida(IllegalArgumentException e) {
        var p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        p.setTitle("Richiesta non valida");
        return p;
    }
}
