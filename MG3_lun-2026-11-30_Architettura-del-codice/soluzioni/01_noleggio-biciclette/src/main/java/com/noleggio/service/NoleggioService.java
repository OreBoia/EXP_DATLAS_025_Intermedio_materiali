package com.noleggio.service;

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
    private final TariffaService tariffe;
    private final Clock orologio;

    public NoleggioService(BiciclettaRepository biciclette, NoleggioRepository noleggi, TariffaService tariffe,
            Clock orologio) {
        this.biciclette = biciclette;
        this.noleggi = noleggi;
        this.tariffe = tariffe;
        this.orologio = orologio;
    }

    public Noleggio avvia(String biciclettaId, String cliente) {
        var bicicletta = biciclette.trova(biciclettaId)
                .orElseThrow(() -> new NonTrovatoException("bicicletta " + biciclettaId));
        if (!bicicletta.disponibile()) {
            throw new OperazioneNonAmmessaException("la bicicletta " + bicicletta.id() + " non è disponibile");
        }
        var noleggio = new Noleggio(UUID.randomUUID().toString(), bicicletta.id(), cliente,
                orologio.instant(), null, null);
        noleggi.salva(noleggio);
        biciclette.salva(bicicletta.conDisponibilita(false));
        return noleggio;
    }

    public Noleggio restituisci(String noleggioId) {
        var noleggio = dettaglio(noleggioId);
        if (noleggio.chiuso()) {
            throw new OperazioneNonAmmessaException("il noleggio è già chiuso");
        }
        var bicicletta = biciclette.trova(noleggio.biciclettaId()).orElseThrow();
        var fine = orologio.instant();
        var chiuso = noleggio.chiusoIl(fine, tariffe.costo(bicicletta.tipo(), noleggio.inizio(), fine));
        noleggi.salva(chiuso);
        biciclette.salva(bicicletta.conDisponibilita(true));
        return chiuso;
    }

    public Noleggio dettaglio(String noleggioId) {
        return noleggi.trova(noleggioId).orElseThrow(() -> new NonTrovatoException("noleggio " + noleggioId));
    }
}
