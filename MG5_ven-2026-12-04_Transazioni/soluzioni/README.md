# MG5 — Soluzioni degli esercizi (per il docente)

**Da non distribuire insieme agli esercizi.** Le tracce sono nella sezione *Esercizi* delle
[slide](../01_slide_transazioni-spring.md). Ogni cartella è un progetto completo (Java 25, Spring Boot 4.1.2, H2 in
memoria), senza Docker: si lancia con `./mvnw test`. Sono soluzioni di riferimento: ne esistono altre valide.

| Esercizio | Soluzione | Test attesi |
|---|---|---|
| Facile | [conto-corrente](01_conto-corrente) | 3 verdi |
| Medio | [prenotazione-sale](02_prenotazione-sale) | 6 verdi (3 + 3 che mostrano i difetti) |
| Difficile | [biglietteria-concerti](03_biglietteria-concerti) | 4 verdi |

In tutti i test la classe **non** è `@Transactional`: il controllo si fa con una query diretta (`JdbcClient`) e la
pulizia a mano, come nelle slide.

---

## Facile — Conto corrente (bonifico)

- [BonificoService](01_conto-corrente/src/main/java/com/conto/BonificoService.java): addebito e accredito nello stesso
  metodo `@Transactional`.
- [Conto](01_conto-corrente/src/main/java/com/conto/Conto.java): l'accredito su un conto bloccato lancia
  `ContoBloccatoException`, una `RuntimeException`, quindi il rollback avviene senza configurare nulla.
- [BonificoServiceTest](01_conto-corrente/src/test/java/com/conto/BonificoServiceTest.java): bonifico riuscito, accredito
  su conto bloccato, conto di destinazione inesistente.

Punti da discutere:
- Il `save()` dopo l'addebito dentro la transazione non serve (dirty checking). È lì per rendere il test significativo:
  togliendo `@Transactional`, 2 test su 3 diventano rossi (saldo 70 invece di 100).
- Senza quel `save()` e senza `@Transactional` il test passerebbe lo stesso, ma per il motivo sbagliato: l'oggetto
  letto è staccato dal contesto di persistenza e la modifica non viene mai scritta. Un test verde non basta: va visto
  anche rosso.
- Con `@Transactional` sulla classe di test, il test del rollback non verificherebbe nulla: il servizio si unirebbe alla
  transazione del test.

## Medio — Prenotazione sale (tre difetti)

Il progetto di partenza da consegnare agli studenti è in [esercizi](../esercizi/02_prenotazione-sale/README.md)
(3 test verdi, difetti non segnalati). La soluzione contiene le due versioni affiancate:
- [PrenotazioneServiceDifettoso](02_prenotazione-sale/src/main/java/com/sale/PrenotazioneServiceDifettoso.java): la
  versione di partenza, con i commenti `DIFETTO` per il docente.
- [PrenotazioneService](02_prenotazione-sale/src/main/java/com/sale/PrenotazioneService.java): la versione corretta,
  con i commenti `CORREZIONE`.

| Difetto | Sintomo | Correzione |
|---|---|---|
| 1. `prenotaOgniSettimana` chiama con `this` il metodo `@Transactional` `prenotaGiorni` | Se la terza settimana è occupata, restano salvate le prime due | `@Transactional` sul metodo chiamato da fuori (oppure `prenotaGiorni` in un altro bean) |
| 2. `prenotaConCaparra` lancia `CaparraRifiutataException`, controllata | La prenotazione resta senza caparra | `rollbackFor = CaparraRifiutataException.class` |
| 3. `@Transactional` sul metodo `private` `cambiaGiorno` | Lo spostamento si perde in silenzio, senza eccezioni | Annotazione sul metodo `public` `sposta` |

- [PrenotazioneServiceTest](02_prenotazione-sale/src/test/java/com/sale/PrenotazioneServiceTest.java): i tre test che lo
  studente scrive. Verificato: con il campo `servizio` di tipo `PrenotazioneServiceDifettoso` falliscono tutti e tre
  (2 prenotazioni invece di 0, 1 invece di 0, giorno non cambiato).
- [PrenotazioneServiceDifettosoTest](02_prenotazione-sale/src/test/java/com/sale/PrenotazioneServiceDifettosoTest.java):
  per la lezione, descrive il comportamento sbagliato della versione di partenza (i test sono verdi perché affermano il
  difetto).

Punti da discutere:
- Difetti 1 e 3 hanno la stessa causa (il proxy viene saltato), ma sintomi diversi: scritture parziali nel primo,
  modifica persa nel terzo. Il terzo è il più insidioso, perché non dà nessun errore.
- Il difetto 3 è anche una self-invocation: un metodo `private` si può chiamare solo dall'interno della classe.
  Spostarlo in `protected` o package-private non basterebbe, perché la chiamata passerebbe comunque da `this`.
- Nel difetto 2 il proxy c'è: `isActualTransactionActive()` vale `true` dentro il metodo (lo mostra il test sulla
  versione difettosa). Il problema è la regola di rollback, non il proxy.
- Alternativa al difetto 2: rendere `CaparraRifiutataException` non controllata. Funziona, ma cambia il contratto del
  metodo per tutti i chiamanti.
- Per scoprire i difetti 1 e 3 è utile `logging.level.org.springframework.transaction=TRACE` (già presente, commentato,
  in `application.properties`): per le chiamate interne non compare nessuna riga di apertura della transazione.

## Difficile — Biglietteria concerti (`@Version` e retry)

- [Concerto](03_biglietteria-concerti/src/main/java/com/biglietteria/Concerto.java): campo `@Version`; `vendiUno()` lancia
  `BigliettiEsauritiException` con il messaggio per l'acquirente.
- [AcquistoService](03_biglietteria-concerti/src/main/java/com/biglietteria/AcquistoService.java): legge il concerto,
  scala un biglietto, calcola il prezzo e salva il biglietto in una transazione. Il conflitto esce al commit.
- [AcquistoConRetry](03_biglietteria-concerti/src/main/java/com/biglietteria/AcquistoConRetry.java): `@Retryable` solo su
  `ObjectOptimisticLockingFailureException`, in un altro bean, fuori dalla transazione. Serve `@EnableResilientMethods`
  (in `BiglietteriaApplication`).
- [AcquistoConcorrenteTest](03_biglietteria-concerti/src/test/java/com/biglietteria/AcquistoConcorrenteTest.java):

| Test | Scenario | Risultato |
|---|---|---|
| `conVersionUnSoloAcquistoRiesceSullUltimoBiglietto` | 1 posto, 2 thread, senza retry | 1 biglietto, l'altro riceve `ObjectOptimisticLockingFailureException` |
| `conIlRetryEntrambiComprano` | 2 posti, 2 thread, con retry | 2 biglietti, il secondo ci riesce al secondo tentativo |
| `ilSecondoRiceveUnMessaggioChiaroQuandoIBigliettiSonoFiniti` | 1 posto, 2 thread, con retry | 1 biglietto, l'altro riceve "Biglietti esauriti per "Rock in Piazza"" |
| `ilRetrySiFermaDopoQuattroTentativi` | conflitto simulato a ogni tentativo | 4 tentativi (1 + `maxRetries = 3`), poi l'eccezione arriva al chiamante |

Come si riproduce il conflitto ogni volta: il mock di `Listino` ferma le prime due chiamate su una `CyclicBarrier`.
Quando i due thread si sbloccano, entrambi hanno già letto la stessa disponibilità; il primo che fa commit vince.
Senza barriera il test dipenderebbe dal caso e a volte passerebbe anche senza `@Version`.

Punti da discutere:
- **Senza `@Version`** (provato commentando la riga): 3 test su 4 diventano rossi. Con 1 posto si vendono 2 biglietti;
  con 2 posti si vendono 2 biglietti ma la disponibilità resta 1 (lost update).
- Il retry sta in un altro bean: se stesse in `AcquistoService` (stesso bean o dentro la transazione), ripeterebbe il
  tentativo con i dati vecchi oppure non passerebbe dal proxy.
- `includes` limita il retry al conflitto: `BigliettiEsauritiException` non si ripete, riprovare non cambierebbe l'esito.
  Il test lo verifica contando le chiamate al listino (2, non 3).
- Il listino non ha effetti esterni, quindi si può ripetere. Un pagamento dentro la transazione verrebbe addebitato a
  ogni tentativo (slide *Avanzato*, ultimo esempio).
- Dopo l'ultimo tentativo l'acquirente riceve un'eccezione tecnica: in un'API va tradotta in una risposta chiara, per
  esempio 409 "troppe richieste contemporanee, riprova".
- Con molti acquirenti sullo stesso concerto i conflitti diventano frequenti: il lock ottimistico è adatto quando sono
  rari. In alternativa si può usare un lock pessimistico (`@Lock(PESSIMISTIC_WRITE)`) o un `UPDATE` condizionato
  (`set disponibili = disponibili - 1 where disponibili > 0`).
