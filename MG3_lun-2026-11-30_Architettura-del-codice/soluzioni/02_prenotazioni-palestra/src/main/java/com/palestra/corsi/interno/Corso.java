package com.palestra.corsi.interno;

import java.util.LinkedHashSet;
import java.util.Set;

class Corso {

    private final String id;
    private final String nome;
    private final int posti;
    private final Set<String> iscritti = new LinkedHashSet<>();

    Corso(String id, String nome, int posti) {
        this.id = id;
        this.nome = nome;
        this.posti = posti;
    }

    synchronized void iscrivi(String socioId) {
        if (iscritti.contains(socioId)) {
            throw new IscrizioneRifiutataException(socioId + " è già iscritto al corso");
        }
        if (iscritti.size() >= posti) {
            throw new IscrizioneRifiutataException("il corso è completo");
        }
        iscritti.add(socioId);
    }

    synchronized int postiLiberi() {
        return posti - iscritti.size();
    }

    String id() {
        return id;
    }

    String nome() {
        return nome;
    }
}
