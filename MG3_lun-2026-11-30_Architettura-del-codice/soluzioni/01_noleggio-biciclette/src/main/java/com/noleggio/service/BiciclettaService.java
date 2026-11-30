package com.noleggio.service;

import com.noleggio.modello.Bicicletta;
import com.noleggio.repository.BiciclettaRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BiciclettaService {

    private final BiciclettaRepository biciclette;

    public BiciclettaService(BiciclettaRepository biciclette) {
        this.biciclette = biciclette;
    }

    public List<Bicicletta> disponibili() {
        return biciclette.tutte().stream().filter(Bicicletta::disponibile).toList();
    }
}
