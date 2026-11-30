package com.noleggio.controller;

import com.noleggio.service.NonTrovatoException;
import com.noleggio.service.OperazioneNonAmmessaException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class GestoreErrori {

    @ExceptionHandler
    ProblemDetail nonTrovato(NonTrovatoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail nonAmmessa(OperazioneNonAmmessaException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
