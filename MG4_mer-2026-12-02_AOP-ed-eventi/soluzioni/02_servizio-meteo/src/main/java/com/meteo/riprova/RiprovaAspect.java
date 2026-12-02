package com.meteo.riprova;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
class RiprovaAspect {

    // "riprova" è il parametro del metodo: dà accesso ai valori dell'annotazione
    @Around("@annotation(riprova)")
    Object esegui(ProceedingJoinPoint chiamata, Riprova riprova) throws Throwable {
        if (riprova.tentativi() < 1) {
            throw new IllegalArgumentException("tentativi deve essere almeno 1");
        }
        for (int tentativo = 1; ; tentativo++) {
            try {
                return chiamata.proceed();   // ogni proceed() esegue di nuovo il metodo
            } catch (Throwable errore) {
                // si rinuncia se l'errore non è tra quelli da riprovare o se i tentativi sono finiti
                if (!riprova.su().isInstance(errore) || tentativo == riprova.tentativi()) {
                    throw errore;
                }
                Thread.sleep(riprova.attesaMs());
            }
        }
    }
}
