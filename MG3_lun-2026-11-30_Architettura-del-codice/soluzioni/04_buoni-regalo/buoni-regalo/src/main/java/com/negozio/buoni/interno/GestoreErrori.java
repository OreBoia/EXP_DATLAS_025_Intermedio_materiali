package com.negozio.buoni.interno;

import com.negozio.buoni.BuonoNonTrovatoException;
import com.negozio.buoni.RegolaViolataException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class GestoreErrori {

    @ExceptionHandler
    ProblemDetail nonTrovato(BuonoNonTrovatoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail regolaViolata(RegolaViolataException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }
}
