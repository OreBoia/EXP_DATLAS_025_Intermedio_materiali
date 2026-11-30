# Soluzione Facile — Noleggio biciclette

La regola da rispettare è **«ogni livello usa solo quello sotto»**: `controller` → `service` → `repository`.
Il package `modello` contiene i dati ed è usabile da tutti.

Traccia: [README dell'esercizio](../../esercizi/01_noleggio-biciclette/README.md). Per lanciare i test:
`./mvnw test` (7 verdi).

## Come si trovano le violazioni

La regola è scritta in [LivelliTest](src/test/java/com/noleggio/LivelliTest.java#L19-L26): definisce i tre
livelli e dichiara chi può essere usato da chi. `consideringOnlyDependenciesInLayers()` ignora tutto ciò che sta
fuori dai tre package, per questo `modello` non ha bisogno di regole.

Sul codice di partenza il test segnala 16 violazioni, che si riducono a tre errori:

| Direzione sbagliata | Righe segnalate | Come si riconosce |
|---|---|---|
| controller → repository | 3 | dal costruttore di `BiciclettaController` |
| repository → service | 3 | dal costruttore di `NoleggioRepository` |
| service → controller | 10 | dagli `import` e dalle firme di `NoleggioService` |

## 1. Il controller usava il repository

**Prima.** [BiciclettaController](../../esercizi/01_noleggio-biciclette/src/main/java/com/noleggio/controller/BiciclettaController.java#L18-L21)
leggeva tutte le biciclette dal repository e filtrava quelle disponibili. La regola «disponibile» stava nel
livello web.

**Dopo.** Nasce [BiciclettaService.disponibili()](src/main/java/com/noleggio/service/BiciclettaService.java#L17-L19):

```java
public List<Bicicletta> disponibili() {
    return biciclette.tutte().stream().filter(Bicicletta::disponibile).toList();
}
```

[BiciclettaController](src/main/java/com/noleggio/controller/BiciclettaController.java#L18-L21) si limita a
chiamarlo. Il filtro è lo stesso di prima: è cambiato solo il livello che lo esegue.

## 2. Il repository chiamava un servizio

**Prima.** [NoleggioRepository.chiudi](../../esercizi/01_noleggio-biciclette/src/main/java/com/noleggio/repository/NoleggioRepository.java#L30-L35)
chiedeva il costo a `TariffaService`, costruiva il noleggio chiuso e lo salvava. L'accesso ai dati calcolava i
prezzi e dipendeva da un livello superiore.

**Dopo.** Il metodo sparisce e le sue tre responsabilità vanno al posto giusto:

| Responsabilità | Dove sta ora |
|---|---|
| Calcolare il costo | [TariffaService.costo](src/main/java/com/noleggio/service/TariffaService.java#L13-L20), chiamato dal servizio |
| Costruire il noleggio chiuso | [Noleggio.chiusoIl](src/main/java/com/noleggio/modello/Noleggio.java#L13-L15) |
| Salvarlo | [NoleggioRepository.salva](src/main/java/com/noleggio/repository/NoleggioRepository.java#L18-L20) |

Il coordinamento è in [NoleggioService.restituisci](src/main/java/com/noleggio/service/NoleggioService.java#L39-L50):

```java
var fine = orologio.instant();
var chiuso = noleggio.chiusoIl(fine, tariffe.costo(bicicletta.tipo(), noleggio.inizio(), fine));
noleggi.salva(chiuso);
```

`fine` viene letto **una sola volta**, così l'istante usato per il costo è lo stesso salvato nel noleggio.
`Noleggio` è un record: `chiusoIl` non lo modifica, ne restituisce uno nuovo.

Il repository ora sa solo [cercare e salvare](src/main/java/com/noleggio/repository/NoleggioRepository.java#L14-L20).

## 3. Il servizio usava i tipi del controller

**Prima.** [NoleggioService](../../esercizi/01_noleggio-biciclette/src/main/java/com/noleggio/service/NoleggioService.java#L25-L36)
riceveva `NuovoNoleggio` e restituiva `NoleggioRisposta`, cioè la richiesta e la risposta HTTP. Se cambiava il
formato JSON, cambiava il caso d'uso.

**Dopo.** Le firme di [NoleggioService](src/main/java/com/noleggio/service/NoleggioService.java#L26) usano solo
valori semplici e tipi di `modello`:

| Prima | Dopo |
|---|---|
| `NoleggioRisposta avvia(NuovoNoleggio)` | `Noleggio avvia(String biciclettaId, String cliente)` |
| `NoleggioRisposta restituisci(String)` | `Noleggio restituisci(String)` |
| `NoleggioRisposta dettaglio(String)` | `Noleggio dettaglio(String)` |

La traduzione passa in [NoleggioController](src/main/java/com/noleggio/controller/NoleggioController.java#L23-L37),
con [NoleggioRisposta.da](src/main/java/com/noleggio/controller/NoleggioRisposta.java#L8-L10):

```java
return NoleggioRisposta.da(servizio.avvia(richiesta.biciclettaId(), richiesta.cliente()));
```

Il metodo privato `cerca` non serve più: `dettaglio` restituisce già il `Noleggio`, quindi
[restituisci lo riusa](src/main/java/com/noleggio/service/NoleggioService.java#L40).

## Cosa non cambia

- L'API HTTP: [NoleggioApiTest](src/test/java/com/noleggio/NoleggioApiTest.java) è identico a quello di partenza.
- La conversione degli errori in 404 e 409:
  [GestoreErrori](src/main/java/com/noleggio/controller/GestoreErrori.java#L10-L21). Sta nel controller e usa le
  eccezioni del servizio, quindi la dipendenza va nel verso giusto.

## Varianti

- **Accettabile:** spostare `NuovoNoleggio` in `modello` come comando del caso d'uso, se non ha annotazioni web.
- **Da discutere:** spostare in `modello` anche `NoleggioRisposta` fa passare il test, ma il formato della
  risposta HTTP resta deciso dal servizio.
- **Non valida:** spostare `TariffaService` in `modello` o fuori dai tre package per nasconderlo al test.

## Da ricordare

Un test di architettura verifica la **direzione delle dipendenze**, non che ogni responsabilità sia nel posto
giusto. Può essere verde anche con un progetto discutibile, come nella seconda variante.
