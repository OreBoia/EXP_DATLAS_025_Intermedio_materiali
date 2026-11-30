# Soluzione Difficile — Biglietteria cinema

Obiettivo: `dominio` e `servizio` non dipendono più da `jakarta.persistence` né da Spring Data. Si ottiene con
**porte** (interfacce scritte con i termini del dominio) e **adattatori** (le classi che le implementano con JPA).

Traccia: [README dell'esercizio](../../esercizi/03_biglietteria-cinema/README.md). Per lanciare i test:
`./mvnw test` (9 verdi).

```
com.cinema
├─ dominio/       Spettacolo, Prenotazione, StatoPrenotazione
│                 SpettacoloRepository, PrenotazioneRepository      ← porte in uscita
├─ servizio/      PrenotazioneService                               ← usa solo le porte
├─ persistenza/   *Entity, *JpaRepository, *JpaAdapter              ← adattatori
└─ web/           PrenotazioneController, GestoreErrori
```

Le dipendenze vanno tutte verso `dominio`: `persistenza` lo conosce, il contrario no.

## 1. Prima la regola

[RegoleArchitetturaTest](src/test/java/com/cinema/RegoleArchitetturaTest.java#L18-L24):

```java
noClasses().that().resideInAnyPackage("com.cinema.dominio..", "com.cinema.servizio..")
        .should().dependOnClassesThat().resideInAnyPackage(
                "jakarta.persistence..",
                "org.springframework.data..",
                "com.cinema.persistenza..")
```

Sul codice di partenza fallisce con 17 violazioni, perché
[Prenotazione](../../esercizi/03_biglietteria-cinema/src/main/java/com/cinema/dominio/Prenotazione.java#L18-L20)
e [Spettacolo](../../esercizi/03_biglietteria-cinema/src/main/java/com/cinema/dominio/Spettacolo.java#L9-L11)
sono entità JPA.

La traccia chiede solo i primi due divieti. Il terzo chiude una scappatoia: un servizio che dichiara un campo di
tipo `PrenotazioneEntity` (resa `public`) non nomina nulla di JPA, e con due soli divieti il test resta verde.
Nella soluzione lo impedisce già il compilatore, perché le entità sono package-private.

`DoNotIncludeTests` limita il controllo al
[codice di produzione](src/test/java/com/cinema/RegoleArchitetturaTest.java#L12-L14).

## 2. Il dominio senza JPA

Le entità diventano record:

- [Spettacolo](src/main/java/com/cinema/dominio/Spettacolo.java#L5-L6)
- [Prenotazione](src/main/java/com/cinema/dominio/Prenotazione.java#L7-L17)

```java
public Prenotazione {
    posti = Set.copyOf(posti);
}

public Prenotazione annullata() {
    return new Prenotazione(id, spettacoloId, cliente, posti, StatoPrenotazione.ANNULLATA, totale);
}
```

Il costruttore compatto copia l'insieme: chi crea la prenotazione non può modificarne i posti in seguito.
`annullata()` non cambia l'oggetto, ne restituisce uno nuovo.

## 3. Le porte

| Porta | Operazioni | Metodo Spring Data che sostituisce |
|---|---|---|
| [SpettacoloRepository](src/main/java/com/cinema/dominio/SpettacoloRepository.java#L6-L9) | `trova` | `findById` |
| [PrenotazioneRepository](src/main/java/com/cinema/dominio/PrenotazioneRepository.java#L8-L15) | `trova`, `confermate`, `salva` | `findById`, `findBySpettacoloIdAndStato`, `save` |

Le porte offrono **solo ciò che il servizio usa**, con nomi del dominio. Non estendono `JpaRepository`:
altrimenti il dominio dipenderebbe ancora da Spring Data.

## 4. Gli adattatori

Tutte le classi di `persistenza` sono package-private.

| Ruolo | Prenotazione | Spettacolo |
|---|---|---|
| Modello del database | [PrenotazioneEntity](src/main/java/com/cinema/persistenza/PrenotazioneEntity.java#L20-L40) | [SpettacoloEntity](src/main/java/com/cinema/persistenza/SpettacoloEntity.java#L10-L22) |
| Interfaccia Spring Data | [PrenotazioneJpaRepository](src/main/java/com/cinema/persistenza/PrenotazioneJpaRepository.java#L8-L11) | [SpettacoloJpaRepository](src/main/java/com/cinema/persistenza/SpettacoloJpaRepository.java#L5-L6) |
| Implementazione della porta | [PrenotazioneJpaAdapter](src/main/java/com/cinema/persistenza/PrenotazioneJpaAdapter.java#L12-L37) | [SpettacoloJpaAdapter](src/main/java/com/cinema/persistenza/SpettacoloJpaAdapter.java#L9-L22) |

L'adattatore traduce nei due sensi con
[`da`](src/main/java/com/cinema/persistenza/PrenotazioneEntity.java#L45-L54) e
[`inDominio`](src/main/java/com/cinema/persistenza/PrenotazioneEntity.java#L56-L58). `SpettacoloEntity` ha solo
`inDominio` perché l'applicazione non scrive spettacoli: li carica
[data.sql](src/main/resources/data.sql). I nomi delle tabelle restano quelli di partenza (`@Table`), quindi lo
script non cambia.

Sulle collezioni la soluzione copia in entrambe le direzioni: verso il dominio con `Set.copyOf`, verso Hibernate
con [`new LinkedHashSet<>`](src/main/java/com/cinema/persistenza/PrenotazioneEntity.java#L50), che è
modificabile. La seconda copia è una precauzione: i test attuali restano verdi anche senza, quindi non la
dimostrano.

## 5. Il servizio

[PrenotazioneService](src/main/java/com/cinema/servizio/PrenotazioneService.java#L20-L26) riceve le porte; Spring
inietta gli adattatori. `@Service` e `@Transactional` restano, perché non sono né JPA né Spring Data.

La logica di [prenota](src/main/java/com/cinema/servizio/PrenotazioneService.java#L28-L49) è la stessa: cambiano
le chiamate alle porte, gli accessori dei record e la costruzione dell'oggetto, che passa dai `set...` a un unico
costruttore.

## 6. La trappola dell'annullamento

[Nel codice di partenza](../../esercizi/03_biglietteria-cinema/src/main/java/com/cinema/servizio/PrenotazioneService.java#L56-L63)
`annulla` modifica l'entità e non chiama `save`: JPA scrive il cambiamento al commit (*dirty checking*).

Dopo il refactoring il servizio lavora su un record che JPA non conosce, quindi
[il salvataggio va chiesto](src/main/java/com/cinema/servizio/PrenotazioneService.java#L51-L59):

```java
var annullata = prenotazione.annullata();
prenotazioni.salva(annullata);
return annullata;
```

Senza `salva` falliscono due test:
[lAnnullamentoRestaSalvatoELiberaIPosti](src/test/java/com/cinema/BiglietteriaApiTest.java#L46-L58) e
[secondoAnnullamentoDa409](src/test/java/com/cinema/BiglietteriaApiTest.java#L60-L67). Il primo se ne accorge
perché rilegge la prenotazione con una nuova chiamata HTTP.

## 7. Il livello web

[PrenotazioneController](src/main/java/com/cinema/web/PrenotazioneController.java#L24-L30) usa gli accessori dei
record (`id()` invece di `getId()`) e
[ordina i posti](src/main/java/com/cinema/web/PrenotazioneController.java#L28) prima di restituirli:
`Set.copyOf` non garantisce un ordine. L'API non cambia e
[BiglietteriaApiTest](src/test/java/com/cinema/BiglietteriaApiTest.java) è identico a quello di partenza.

## Errori frequenti

- Lasciare nel servizio i repository Spring Data «tanto sono interfacce»: la regola resta rossa.
- Provare la regola aggiungendo solo un `import`: ArchUnit analizza il bytecode, serve una dipendenza vera, per
  esempio un campo di tipo `JpaRepository`.

## Varianti e limiti

- Anche una sola porta (per esempio `ArchivioPrenotazioni`) soddisfa l'esercizio.
- Non è svolta la parte facoltativa (regole spostate nel dominio e testate senza Spring).
- Due prenotazioni concorrenti dello stesso posto non sono gestite, né prima né dopo: è un tema di transazioni
  (MG5).
