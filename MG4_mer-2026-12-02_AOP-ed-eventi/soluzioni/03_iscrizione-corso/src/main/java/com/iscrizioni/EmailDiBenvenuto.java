package com.iscrizioni;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class EmailDiBenvenuto {

    private final InvioEmail email;

    EmailDiBenvenuto(InvioEmail email) {
        this.email = email;
    }

    // fase predefinita: AFTER_COMMIT. Con un rollback il metodo non viene chiamato.
    // Non scrive sul database, quindi non serve una nuova transazione (REQUIRES_NEW).
    @TransactionalEventListener
    void su(IscrizioneConfermata evento) {
        email.invia(evento.email(), "Benvenuto al corso " + evento.corso());
    }
}
