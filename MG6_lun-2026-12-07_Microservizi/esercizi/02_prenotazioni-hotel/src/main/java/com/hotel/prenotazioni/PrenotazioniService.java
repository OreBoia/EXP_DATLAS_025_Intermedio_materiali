package com.hotel.prenotazioni;

import com.hotel.camere.Camera;
import com.hotel.camere.CamereService;
import com.hotel.fatturazione.FatturazioneService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Modulo "prenotazioni": prenota una camera e chiede la fattura al modulo "fatturazione".
// Oggi la chiamata alla fatturazione è un normale metodo Java, nella stessa transazione
@Service
public class PrenotazioniService {

    private final PrenotazioneRepository prenotazioni;
    private final CamereService camere;
    private final FatturazioneService fatturazione;

    public PrenotazioniService(PrenotazioneRepository prenotazioni, CamereService camere,
                               FatturazioneService fatturazione) {
        this.prenotazioni = prenotazioni;
        this.camere = camere;
        this.fatturazione = fatturazione;
    }

    @Transactional
    public Prenotazione prenota(NuovaPrenotazione nuova) {
        if (!nuova.arrivo().isBefore(nuova.partenza())) {
            throw new IllegalArgumentException("La partenza deve essere dopo l'arrivo");
        }
        Camera camera = camere.trova(nuova.cameraId());
        if (prenotazioni.existsByCameraIdAndArrivoLessThanAndPartenzaGreaterThan(
                camera.getId(), nuova.partenza(), nuova.arrivo())) {
            throw new PrenotazioneNonAmmessaException("Camera occupata nelle date richieste");
        }
        Prenotazione prenotazione = prenotazioni.save(
                new Prenotazione(camera, nuova.cliente(), nuova.arrivo(), nuova.partenza()));
        fatturazione.emetti(prenotazione);
        return prenotazione;
    }
}
