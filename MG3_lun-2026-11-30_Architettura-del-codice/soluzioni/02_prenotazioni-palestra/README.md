# Soluzione Medio — Prenotazioni palestra

Monolite modulare con due moduli, `abbonamenti` e `corsi`. Con Spring Modulith ogni package diretto sotto quello
dell'[applicazione](src/main/java/com/palestra/PalestraApplication.java#L8-L10) è un modulo; per impostazione
predefinita sono pubblici solo i tipi del package radice del modulo, non quelli dei sotto-package.

Traccia: [README dell'esercizio](../../esercizi/02_prenotazioni-palestra/README.md). Per lanciare i test:
`./mvnw test` (9 verdi).

```
com.palestra
├─ abbonamenti/
│  ├─ Abbonamenti                 ← API del modulo (nuova)
│  └─ interno/  AbbonamentiService (nuovo), AbbonamentoArchivio, Abbonamento
└─ corsi/
   ├─ package-info.java           ← dipendenze consentite (nuovo)
   └─ interno/  IscrizioneService, CorsoController, Corso, CorsoArchivio, ...
```

## 1. Il test che fa emergere il problema

[ArchitetturaTest](src/test/java/com/palestra/ArchitetturaTest.java#L8-L13) è di poche righe:

```java
ApplicationModules moduli = ApplicationModules.of(PalestraApplication.class);

@Test
void confiniRispettati() {
    moduli.verify();
}
```

`verify()` fallisce se ci sono cicli tra moduli, accessi a tipi non esposti o dipendenze non consentite. Sul
codice di partenza segnala 6 violazioni, tra cui:

```
Module 'corsi' depends on non-exposed type com.palestra.abbonamenti.interno.AbbonamentoArchivio within module 'abbonamenti'!
Module 'corsi' depends on non-exposed type com.palestra.abbonamenti.interno.Abbonamento within module 'abbonamenti'!
```

Il messaggio risponde alle tre domande della traccia: sbaglia `corsi`, usa `AbbonamentoArchivio` e
`Abbonamento`, che appartengono ad `abbonamenti`.

Il compilatore non se ne accorge perché le due classi sono `public`: devono esserlo per essere visibili tra
package Java diversi dello stesso modulo, come ricorda il commento in
[AbbonamentoArchivio](src/main/java/com/palestra/abbonamenti/interno/AbbonamentoArchivio.java#L10-L12).

## 2. Il vero problema: la regola è nel modulo sbagliato

In [IscrizioneService di partenza](../../esercizi/02_prenotazioni-palestra/src/main/java/com/palestra/corsi/interno/IscrizioneService.java#L22-L29)
è `corsi` a decidere quando un abbonamento è valido:

```java
var oggi = LocalDate.now(orologio);
boolean attivo = abbonamenti.perSocio(socioId)
        .filter(a -> !a.sospeso())
        .map(Abbonamento::scadenza)
        .filter(scadenza -> !scadenza.isBefore(oggi))
        .isPresent();
```

La correzione non è solo «rendere visibile» una classe: `corsi` deve fare una domanda e ricevere una risposta.

## 3. L'API del modulo

[Abbonamenti](src/main/java/com/palestra/abbonamenti/Abbonamenti.java#L4-L7) sta nel package radice ed è tutto
ciò che gli altri moduli possono sapere:

```java
public interface Abbonamenti {

    boolean attivo(String socioId);
}
```

Riceve una `String` e restituisce un `boolean`: nessun tipo interno compare nella firma.

## 4. L'implementazione interna

[AbbonamentiService](src/main/java/com/palestra/abbonamenti/interno/AbbonamentiService.java#L20-L26) implementa
l'interfaccia e contiene la regola:

```java
public boolean attivo(String socioId) {
    var oggi = LocalDate.now(orologio);
    return archivio.perSocio(socioId)
            .filter(a -> !a.sospeso() && !a.scadenza().isBefore(oggi))
            .isPresent();
}
```

- `!isBefore(oggi)` significa che **il giorno di scadenza è ancora valido**.
- Un socio senza abbonamento produce un `Optional` vuoto, quindi `false`.
- La classe è package-private: fuori dal package si può usare solo tramite l'interfaccia. Spring la trova
  comunque, grazie a `@Service`.
- Il `Clock` è il bean definito in [PalestraApplication](src/main/java/com/palestra/PalestraApplication.java#L16-L19).

## 5. Il modulo `corsi` dopo la correzione

[IscrizioneService](src/main/java/com/palestra/corsi/interno/IscrizioneService.java#L17-L23) dipende
dall'interfaccia:

```java
void iscrivi(String corsoId, String socioId) {
    var corso = corsi.trova(corsoId).orElseThrow(() -> new CorsoNonTrovatoException(corsoId));
    if (!abbonamenti.attivo(socioId)) {
        throw new AbbonamentoNonValidoException(socioId);
    }
    corso.iscrivi(socioId);
}
```

Spariscono date, sospensioni e `Clock`. L'ordine dei controlli resta quello di partenza: corso inesistente (404),
abbonamento non valido (422), poi posti e doppia iscrizione (409) in
[Corso.iscrivi](src/main/java/com/palestra/corsi/interno/Corso.java#L19-L27). La traduzione in codici HTTP è in
[GestoreErrori](src/main/java/com/palestra/corsi/interno/GestoreErrori.java#L11-L24), che non cambia.

## 6. La direzione della dipendenza

[package-info.java di corsi](src/main/java/com/palestra/corsi/package-info.java#L1-L5), non richiesto dalla
traccia:

```java
@ApplicationModule(allowedDependencies = "abbonamenti")
package com.palestra.corsi;
```

`corsi` può dipendere solo da `abbonamenti`. Con `allowedDependencies = {}` il test fallirebbe
(`Allowed targets: none`), perché sarebbe vietata anche l'API. Per vietare ad `abbonamenti` di dipendere da altri
moduli si mette `allowedDependencies = {}` nel suo `package-info.java`.

## Alternativa: interfaccia nominata

Si può spostare `Abbonamenti` in `com.palestra.abbonamenti.api` e dichiarare quel package come interfaccia
nominata:

```java
@NamedInterface("api")
package com.palestra.abbonamenti.api;

import org.springframework.modulith.NamedInterface;
```

In `corsi` va allora scritto `allowedDependencies = "abbonamenti::api"`. Lasciando `"abbonamenti"` il test
fallisce, perché quel valore autorizza solo il package radice del modulo.

## Soluzioni da evitare

- **Spostare archivio e record nel package radice.** Il test passa, ma diventano API: `corsi` continua a
  conoscere la regola, può chiamare `salva` e ogni modifica agli abbonamenti lo può rompere.
- **Un'interfaccia che restituisce `Abbonamento`.** È un tipo interno: la violazione rimane.

## Verifica del comportamento

[IscrizioniApiTest](src/test/java/com/palestra/IscrizioniApiTest.java#L23-L38) è identico a quello di partenza.
Copre i casi limite con i
[soci di prova](src/main/java/com/palestra/abbonamenti/interno/AbbonamentoArchivio.java#L16-L23): `bruno` scade
oggi e si iscrive; `carla` (scaduto), `dario` (sospeso) e un socio sconosciuto ricevono 422.
