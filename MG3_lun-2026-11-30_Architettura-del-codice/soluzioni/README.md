# MG3 — Soluzioni degli esercizi (per il docente)

**Da non distribuire insieme agli esercizi.** Ogni cartella è il progetto completo e risolto: si lancia con
`./mvnw test`. Nei primi tre i test di comportamento sono identici a quelli di partenza; il Progetto si costruisce da
zero e non ha un progetto di partenza. Sono soluzioni di riferimento: ne esistono altre valide.

| Esercizio | Soluzione | Test attesi |
|---|---|---|
| Facile | [noleggio-biciclette](01_noleggio-biciclette) | 7 verdi |
| Medio | [prenotazioni-palestra](02_prenotazioni-palestra) | 9 verdi |
| Difficile | [biglietteria-cinema](03_biglietteria-cinema) | 9 verdi |
| Progetto | [buoni-regalo](04_buoni-regalo/buoni-regalo) | 20 verdi |
| Progetto, estensioni | [buoni-regalo-estensioni](04_buoni-regalo/buoni-regalo-estensioni) | 22 verdi |

Per vedere tutte le differenze di un esercizio, dalla cartella che contiene `esercizi/` e `soluzioni/`:

```bash
diff -ru --exclude=target --exclude=README.md esercizi/01_noleggio-biciclette soluzioni/01_noleggio-biciclette
```

---

## Facile — Noleggio biciclette

### Le tre violazioni

| Violazione | Dove | Perché è un problema | Correzione |
|---|---|---|---|
| controller → repository | `BiciclettaController` usa `BiciclettaRepository` e filtra le disponibili | La regola «disponibile» finisce nel livello web | Nuovo `BiciclettaService.disponibili()`; il controller usa il servizio |
| repository → service | `NoleggioRepository.chiudi` chiama `TariffaService` | L'accesso ai dati calcola i prezzi e dipende da chi sta sopra | `chiudi` sparisce; `NoleggioService` calcola il costo e chiama `salva` |
| service → controller | `NoleggioService` riceve `NuovoNoleggio` e restituisce `NoleggioRisposta` | Se cambia il formato HTTP cambia il caso d'uso | Il servizio riceve i valori e restituisce `Noleggio`; la conversione sta nel controller |

La terza è la più difficile da vedere: le prime due saltano fuori dai costruttori, questa dagli `import` e dalle firme.

### Varianti
- Accettabile: spostare `NuovoNoleggio` in `modello` come comando del caso d'uso, se non ha annotazioni web.
- Da discutere: spostare anche `NoleggioRisposta` in `modello` rende verde il test, ma il formato della risposta HTTP
  resta deciso dal servizio.
- Non valida: spostare `TariffaService` in `modello` o in un package fuori dai livelli per nasconderlo al test.

---

## Medio — Prenotazioni palestra

### Il test che fallisce
`ArchitetturaTest` chiama `ApplicationModules.of(PalestraApplication.class).verify()`. Sul codice di partenza il
messaggio contiene righe come questa:

```
Module 'corsi' depends on non-exposed type com.palestra.abbonamenti.interno.AbbonamentoArchivio within module 'abbonamenti'!
```

### Correzione
1. `abbonamenti/Abbonamenti.java`: API del modulo, con il solo metodo `boolean attivo(String socioId)`.
2. `abbonamenti/interno/AbbonamentiService.java`: la implementa e contiene la regola.
3. `corsi/interno/IscrizioneService.java`: usa `Abbonamenti`; non vede più date né sospensioni (e non serve più il
   `Clock`).
4. `corsi/package-info.java` (in più rispetto alla richiesta): `allowedDependencies = "abbonamenti"`.

### Alternativa con interfaccia nominata
Spostare `Abbonamenti` in `com.palestra.abbonamenti.api` e aggiungere in quel package:

```java
@NamedInterface("api")
package com.palestra.abbonamenti.api;

import org.springframework.modulith.NamedInterface;
```

In `corsi` la dipendenza consentita diventa `"abbonamenti::api"`. Lasciando `"abbonamenti"`, `verify()` fallisce:
quel valore autorizza solo il package radice del modulo.

### Risposte alle domande
- **Dove sta la regola?** Prima in `corsi`, ora in `abbonamenti`, che possiede i dati. Se cambia (per esempio una
  tolleranza dopo la scadenza) si modifica un solo modulo.
- **Perché non spostare le classi nel package radice?** Il test passa, ma archivio e modello dei dati diventano API:
  `corsi` continua a conoscere la regola, può anche chiamare `salva` e ogni modifica agli abbonamenti lo può rompere.
  Spostare solo `AbbonamentoArchivio` non basta, perché `corsi` usa anche `Abbonamento`.
- **Come dichiarare la direzione?** `allowedDependencies = "abbonamenti"` su `corsi`. Per vietare esplicitamente a
  `abbonamenti` di dipendere da altri moduli: `@ApplicationModule(allowedDependencies = {})` nel suo `package-info.java`.

### Errori possibili
- Esporre un'interfaccia che restituisce `Abbonamento` (tipo interno): la violazione rimane.
- Mettere `allowedDependencies = {}` su `corsi`: vieta anche l'uso dell'API.

---

## Difficile — Biglietteria cinema

### Struttura finale

```
com.cinema
├─ dominio/        Spettacolo, Prenotazione (record), StatoPrenotazione
│                  SpettacoloRepository, PrenotazioneRepository   ← porte in uscita
├─ servizio/       PrenotazioneService                            ← usa solo le porte
├─ persistenza/    *Entity, *JpaRepository, *JpaAdapter           ← adattatori, tutti package-private
└─ web/            PrenotazioneController
```

- Due porte, una per aggregato. Anche una sola porta (come `ArchivioPrenotazioni`) soddisfa l'esercizio.
- I nomi delle tabelle restano quelli di partenza (`@Table`), quindi `data.sql` non cambia.
- Il controller cambia solo i nomi dei metodi (`getId()` → `id()`), perché il dominio ora è fatto di record.

### La regola
È in `RegoleArchitetturaTest`. Oltre a `jakarta.persistence` e `org.springframework.data` vieta anche
`com.cinema.persistenza`: con i soli primi due divieti, un servizio che dichiara un campo di tipo
`PrenotazioneEntity` (resa `public`) passa il controllo. Nella soluzione lo impedisce già il compilatore, perché le
entità sono package-private.

Sul codice di partenza la regola fallisce perché le classi di `dominio` sono entità JPA. Per provarla dopo il
refactoring serve una dipendenza vera, per esempio un campo di tipo `JpaRepository`: un `import` non usato non compare
nel bytecode.

### La trappola dell'annullamento
Nel codice di partenza `annulla` modifica l'entità senza chiamare `save`: il cambiamento viene scritto al commit
(*dirty checking*). Con il dominio separato dall'entità serve `prenotazioni.salva(annullata)`. Senza quella riga
falliscono `lAnnullamentoRestaSalvatoELiberaIPosti` e `secondoAnnullamentoDa409`.

### Altri errori possibili
- Lasciare nel servizio i repository Spring Data «tanto sono interfacce»: la regola resta rossa.
- Una porta che estende `JpaRepository`: il dominio dipende ancora da Spring Data.
- Passare al record la collezione di Hibernate senza copiarla, o a Hibernate un `Set` non modificabile: la soluzione
  copia in entrambe le direzioni.

### Non incluso
- La parte facoltativa (regole spostate nel dominio e testate senza Spring).
- Due prenotazioni concorrenti dello stesso posto non sono gestite, né prima né dopo: è un tema di transazioni (MG5).

---

## Progetto — Buoni regalo

La traccia è nelle slide, sezione «Esercizi».

### Struttura (`04_buoni-regalo/buoni-regalo`)

```
com.negozio
├─ BuoniApplication                       ← classe principale, bean Clock
└─ buoni/                                 ← modulo
   ├─ GestioneBuoni                       ← porta in ingresso
   ├─ BuonoId, DettaglioBuono, StatoBuono ← tipi delle firme
   ├─ RegolaViolataException, BuonoNonTrovatoException
   ├─ dominio/   Buono, Importo, BuonoRepository (porta in uscita)
   └─ interno/   BuoniService, BuonoController, GestoreErrori, BuonoInMemoriaAdapter
```

### Dove stanno le regole

| Regola | Dove |
|---|---|
| Importo di emissione tra 10 e 500 | `Buono.emetti` |
| Spesa positiva e non superiore al saldo | `Buono.spendi` |
| Saldo zero = esaurito | `Buono.esaurito`, `Buono.stato` |
| Scadenza a 12 mesi, ultimo giorno valido | `Buono.emetti`, `Buono.scadutoIl` |
| Importo non negativo, al massimo due decimali (scelta della soluzione) | `Importo` |

### Scelte da discutere in aula
- **La data è un parametro.** `Buono` non chiama `LocalDate.now()`: il servizio la ricava da un `Clock` e il test
  prova la scadenza senza aspettare un anno.
- **La porta in ingresso usa `BigDecimal`, non `Importo`.** `Importo` sta in `dominio`, quindi non può comparire nelle
  firme dell'API del modulo. Chi preferisce usarlo deve spostarlo nel package `buoni`: contraddice la traccia, ma è
  coerente con la regola delle slide sui tipi dell'API.
- **`BigDecimal` e `equals`.** `10` e `10.00` non sono uguali per `equals`: `Importo` porta sempre la scala a 2.
- **`Buono.ricostruisci`** serve agli adattatori e salta le regole di emissione (un buono già speso può avere saldo
  sotto 10).
- **L'adattatore in memoria salva copie.** Se restituisse lo stesso oggetto, un servizio senza `salva` sembrerebbe
  corretto e si romperebbe passando a JPA. Con le copie, togliendo `salva` dopo la spesa fallisce
  `BuoniApiTest.siEmetteSiSpendeESiRilegge`.

### Errori possibili
- Controlli sul saldo nel servizio o nel controller, con `Buono` ridotto a getter e setter.
- Annotazioni JPA su `Buono` quando si passa a H2, invece di un'entità separata.
- Restituire `Buono` dalla porta in ingresso: l'aggregato esce dal modulo.

### Estensioni (`04_buoni-regalo/buoni-regalo-estensioni`)
- **JPA:** `BuonoInMemoriaAdapter` è sostituito da `BuonoEntity`, `BuonoJpaRepository` e `BuonoJpaAdapter`.
  Il dominio è identico.
- **Notifiche:** il servizio pubblica `BuonoEsaurito` (evento nel package `buoni`), ascoltato da
  `notifiche/interno/AvvisoBuonoEsaurito`. È l'unica modifica al servizio.
- `ArchitetturaTest` esegue `verify()`: se `notifiche` usa `buoni.dominio.Buono`, fallisce.

Per confrontare le due versioni, dalla cartella `soluzioni/04_buoni-regalo/`:

```bash
diff -r --exclude=target buoni-regalo/src buoni-regalo-estensioni/src
```

### Non incluso
Il servizio non è transazionale e non c'è controllo di concorrenza: due spese contemporanee sullo stesso buono
possono sovrascriversi. Servono `@Transactional` e un blocco, per esempio `@Version` (tema di MG5).
