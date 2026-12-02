package com.iscrizioni;

/** Passo successivo alla registrazione, nella stessa transazione: se fallisce, si annulla tutto. */
public interface Contabilita {

    void registraQuota(Long iscrizioneId);
}
