# MG4 — Soluzioni degli esercizi (per il docente)

**Da non distribuire insieme agli esercizi.** Le tracce sono nella sezione *Esercizi* delle
[slide](../01_slide_aop-ed-eventi-applicativi.md). Ogni cartella è un progetto completo (Java 25, Spring Boot 4.1.2),
senza Docker: si lancia con `./mvnw test`. Sono soluzioni di riferimento: ne esistono altre valide.

| Esercizio | Soluzione | Test attesi |
|---|---|---|
| Facile | [prenotazioni-ristorante](01_prenotazioni-ristorante) | 3 verdi |
| Medio | [servizio-meteo](02_servizio-meteo) | 5 verdi |
| Difficile | [iscrizione-corso](03_iscrizione-corso) | 2 verdi |

---

## Facile — Prenotazioni ristorante (`@Loggato`)

- [Loggato](01_prenotazioni-ristorante/src/main/java/com/ristorante/log/Loggato.java): annotazione con
  `@Retention(RUNTIME)`.
- [LoggatoAspect](01_prenotazioni-ristorante/src/main/java/com/ristorante/log/LoggatoAspect.java): `@Around`, con il log
  nel `finally` per registrare anche le chiamate fallite.
- [LoggatoAspectTest](01_prenotazioni-ristorante/src/test/java/com/ristorante/LoggatoAspectTest.java): legge il log con
  `OutputCaptureExtension`.

Punti da discutere:
- `prenotaDaDentro` esegue il metodo ma non scrive il log: `this.prenota(..)` non passa dal proxy.
- Il test negativo da solo non basta (passerebbe anche con l'aspect rotto): ha valore insieme a quello positivo.
- Registrare gli argomenti può mettere dati personali nei log: nel codice vero vanno filtrati.

## Medio — Servizio meteo (`@Riprova` e `@Retryable`)

La traccia dice di sostituire l'aspect con `@Retryable`: qui le due versioni restano affiancate
([con aspect](02_servizio-meteo/src/main/java/com/meteo/client/MeteoClientConAspect.java),
[con @Retryable](02_servizio-meteo/src/main/java/com/meteo/client/MeteoClientConRetryable.java)) per confrontarle negli
stessi [test](02_servizio-meteo/src/test/java/com/meteo/RetryTest.java).

| Se il servizio va sempre in timeout | `@Riprova(tentativi = 3)` | `@Retryable(maxRetries = 3, delay = 100, multiplier = 2)` |
|---|---|---|
| Chiamate totali | 3 | 4 |
| Pause | 100, 100 ms | circa 100, 200, 400 ms |
| Eccezione finale | `TimeoutMeteoException` | `TimeoutMeteoException` |

- `tentativi` conta tutte le chiamate, `maxRetries` solo le ripetizioni: per avere 3 chiamate serve `maxRetries = 2`.
- Il numero 3 contro 4 è voluto, per far emergere questa differenza.
- I test controllano solo la durata minima delle pause: un limite massimo fallirebbe su una macchina carica.
- Serve `@EnableResilientMethods` (in `MeteoApplication`): senza, `@Retryable` non ha effetto.
- L'aspect a mano non gestisce crescita dell'attesa, tetto massimo e variazione casuale.

## Difficile — Iscrizione a un corso (`IscrizioneConfermata`)

- [IscrizioneService](03_iscrizione-corso/src/main/java/com/iscrizioni/IscrizioneService.java): salva, pubblica
  l'evento e poi registra la quota, tutto nella stessa transazione.
- [EmailDiBenvenuto](03_iscrizione-corso/src/main/java/com/iscrizioni/EmailDiBenvenuto.java):
  `@TransactionalEventListener`, fase predefinita `AFTER_COMMIT`.
- [IscrizioneEventoTest](03_iscrizione-corso/src/test/java/com/iscrizioni/IscrizioneEventoTest.java): per far fallire
  la transazione dopo la pubblicazione, il mock di `Contabilita` lancia un'eccezione.

Punti da discutere:
- Il test non deve essere `@Transactional`: senza commit il listener non partirebbe.
- Provare a sostituire `@TransactionalEventListener` con `@EventListener`: il test del fallimento diventa rosso,
  perché l'e-mail parte subito.
- Se l'invio fallisce dopo il commit, l'iscrizione resta e l'e-mail è persa (registro eventi in MG5, outbox in MG9).
