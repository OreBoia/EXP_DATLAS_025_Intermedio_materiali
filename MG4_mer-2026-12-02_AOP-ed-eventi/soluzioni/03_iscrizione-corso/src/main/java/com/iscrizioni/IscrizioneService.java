package com.iscrizioni;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IscrizioneService {

    private final IscrizioneRepository iscrizioni;
    private final Contabilita contabilita;
    private final ApplicationEventPublisher eventi;

    IscrizioneService(IscrizioneRepository iscrizioni, Contabilita contabilita, ApplicationEventPublisher eventi) {
        this.iscrizioni = iscrizioni;
        this.contabilita = contabilita;
        this.eventi = eventi;
    }

    @Transactional
    public Long iscrivi(String email, String corso) {
        var iscrizione = iscrizioni.save(new Iscrizione(email, corso));
        // il servizio non sa chi ascolta: non conosce l'invio delle e-mail
        eventi.publishEvent(new IscrizioneConfermata(iscrizione.getId(), email, corso));
        contabilita.registraQuota(iscrizione.getId());   // può fallire DOPO la pubblicazione
        return iscrizione.getId();
    }
}
