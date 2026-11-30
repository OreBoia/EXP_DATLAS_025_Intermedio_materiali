package com.shopflow.ordini.client;

import com.shopflow.comune.Result;
import com.shopflow.ordini.ErroreOrdine;
import com.shopflow.ordini.client.MagazzinoClient.Giacenza;
import com.shopflow.ordini.client.MagazzinoClient.RichiestaRiserva;
import com.shopflow.ordini.client.MagazzinoClient.Riserva;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

// MG4 Intermedio: resilienza dichiarativa (richiede @EnableResilientMethods, vedi comune.ResilienzaConfig)
// MG2 Avanzato: adattatore in uscita che traduce le eccezioni HTTP in errori di dominio
@Service
public class MagazzinoGateway {

    private final MagazzinoClient client;

    MagazzinoGateway(MagazzinoClient client) {
        this.client = client;
    }

    @Retryable(
        includes = ResourceAccessException.class,   // riprova solo per timeout e problemi di rete
        maxRetries = 3,                              // 3 tentativi dopo il primo: 4 chiamate in tutto
        delay = 200, multiplier = 2,                 // attese di circa 200, 400, 800 ms
        maxDelay = 2000, jitter = 50)                // tetto massimo e variazione casuale
    public Giacenza giacenza(String sku) {
        return client.giacenza(sku, null);
    }

    @ConcurrencyLimit(10)                            // al massimo 10 chiamate contemporanee
    public Riserva riserva(RichiestaRiserva richiesta) {
        return client.riserva(richiesta);
    }

    // Gli errori tornano come Result (MG1): i dettagli HTTP non arrivano al servizio di dominio
    public Result<Riserva, ErroreOrdine> riservaSicura(RichiestaRiserva richiesta) {
        try {
            return new Result.Ok<>(client.riserva(richiesta));
        } catch (HttpClientErrorException.NotFound e) {                      // 404: articolo sconosciuto
            return new Result.Errore<>(new ErroreOrdine.ArticoloSconosciuto(richiesta.sku()));
        } catch (HttpServerErrorException | ResourceAccessException e) {    // 5xx oppure timeout/rete
            return new Result.Errore<>(new ErroreOrdine.MagazzinoNonDisponibile());
        }
    }
}
