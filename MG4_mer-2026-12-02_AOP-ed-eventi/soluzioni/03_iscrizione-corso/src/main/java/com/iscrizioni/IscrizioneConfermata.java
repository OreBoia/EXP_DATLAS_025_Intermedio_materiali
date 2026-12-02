package com.iscrizioni;

/** L'evento: un record immutabile con ciò che serve a chi ascolta. */
public record IscrizioneConfermata(Long iscrizioneId, String email, String corso) {
}
