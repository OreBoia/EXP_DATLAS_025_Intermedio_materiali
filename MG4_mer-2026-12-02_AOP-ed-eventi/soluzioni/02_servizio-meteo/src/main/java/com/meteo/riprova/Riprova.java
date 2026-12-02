package com.meteo.riprova;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Riprova {

    /** Numero totale di chiamate, la prima compresa. */
    int tentativi() default 3;

    /** Attesa fissa tra un tentativo e il successivo. */
    long attesaMs() default 100;

    /** Solo questa eccezione fa riprovare. */
    Class<? extends Throwable> su();
}
