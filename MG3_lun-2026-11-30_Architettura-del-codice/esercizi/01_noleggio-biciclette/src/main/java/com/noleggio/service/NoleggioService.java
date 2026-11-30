package com.noleggio.service;

import com.noleggio.controller.NoleggioRisposta;
import com.noleggio.controller.NuovoNoleggio;
import com.noleggio.modello.Noleggio;
import com.noleggio.repository.BiciclettaRepository;
import com.noleggio.repository.NoleggioRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class NoleggioService {

    private final BiciclettaRepository biciclette;
    private final NoleggioRepository noleggi;
    private final Clock orologio;

    public NoleggioService(BiciclettaRepository biciclette, NoleggioRepository noleggi, Clock orologio) {
        this.biciclette = biciclette;
        this.noleggi = noleggi;
        this.orologio = orologio;
    }

    public NoleggioRisposta avvia(NuovoNoleggio richiesta) {
        var bicicletta = biciclette.trova(richiesta.biciclettaId())
                .orElseThrow(() -> new NonTrovatoException("bicicletta " + richiesta.biciclettaId()));
        if (!bicicletta.disponibile()) {
            throw new OperazioneNonAmmessaException("la bicicletta " + bicicletta.id() + " non è disponibile");
        }
        var noleggio = new Noleggio(UUID.randomUUID().toString(), bicicletta.id(), richiesta.cliente(),
                orologio.instant(), null, null);
        noleggi.salva(noleggio);
        biciclette.salva(bicicletta.conDisponibilita(false));
        return NoleggioRisposta.da(noleggio);
    }

    public NoleggioRisposta restituisci(String noleggioId) {
        var noleggio = cerca(noleggioId);
        if (noleggio.chiuso()) {
            throw new OperazioneNonAmmessaException("il noleggio è già chiuso");
        }
        var bicicletta = biciclette.trova(noleggio.biciclettaId()).orElseThrow();
        var chiuso = noleggi.chiudi(noleggio, bicicletta.tipo(), orologio.instant());
        biciclette.salva(bicicletta.conDisponibilita(true));
        return NoleggioRisposta.da(chiuso);
    }

    public NoleggioRisposta dettaglio(String noleggioId) {
        return NoleggioRisposta.da(cerca(noleggioId));
    }

    private Noleggio cerca(String id) {
        return noleggi.trova(id).orElseThrow(() -> new NonTrovatoException("noleggio " + id));
    }
}
