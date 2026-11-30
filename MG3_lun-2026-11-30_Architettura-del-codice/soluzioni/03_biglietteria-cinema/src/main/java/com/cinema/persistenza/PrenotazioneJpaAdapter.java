package com.cinema.persistenza;

import com.cinema.dominio.Prenotazione;
import com.cinema.dominio.PrenotazioneRepository;
import com.cinema.dominio.StatoPrenotazione;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

// ADATTATORE in uscita
@Repository
class PrenotazioneJpaAdapter implements PrenotazioneRepository {

    private final PrenotazioneJpaRepository jpa;

    PrenotazioneJpaAdapter(PrenotazioneJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Prenotazione> trova(UUID id) {
        return jpa.findById(id).map(PrenotazioneEntity::inDominio);
    }

    @Override
    public List<Prenotazione> confermate(Long spettacoloId) {
        return jpa.findBySpettacoloIdAndStato(spettacoloId, StatoPrenotazione.CONFERMATA).stream()
                .map(PrenotazioneEntity::inDominio)
                .toList();
    }

    @Override
    public void salva(Prenotazione prenotazione) {
        jpa.save(PrenotazioneEntity.da(prenotazione));
    }
}
