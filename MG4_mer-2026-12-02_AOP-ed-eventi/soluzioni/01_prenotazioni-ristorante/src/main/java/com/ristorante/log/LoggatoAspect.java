package com.ristorante.log;

import java.util.Arrays;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
class LoggatoAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggatoAspect.class);

    // @Around perché serve misurare il tempo prima e dopo la chiamata
    @Around("@annotation(com.ristorante.log.Loggato)")
    Object registra(ProceedingJoinPoint chiamata) throws Throwable {
        long inizio = System.nanoTime();
        try {
            return chiamata.proceed();
        } finally {   // il log compare anche se il metodo lancia un'eccezione
            long ms = (System.nanoTime() - inizio) / 1_000_000;
            log.info("{} argomenti={} durata={} ms",
                    chiamata.getSignature().toShortString(), Arrays.toString(chiamata.getArgs()), ms);
        }
    }
}
