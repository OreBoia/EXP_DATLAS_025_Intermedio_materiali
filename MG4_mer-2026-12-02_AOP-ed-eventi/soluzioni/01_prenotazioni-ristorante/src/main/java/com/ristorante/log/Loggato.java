package com.ristorante.log;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marca i metodi di cui registrare nome, argomenti e durata. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)   // senza RUNTIME l'aspect non vede l'annotazione
public @interface Loggato {
}
