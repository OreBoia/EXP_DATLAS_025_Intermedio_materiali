# Soluzione Progetto — Buoni regalo

Mini progetto con un solo modulo, `buoni`, costruito con porte e adattatori. La traccia è nelle
[slide](../../../01_slide_architettura-del-codice.md), sezione «Esercizi». Per lanciare i test: `./mvnw test`
(20 verdi).

La versione con JPA e notifiche è in [buoni-regalo-estensioni](../buoni-regalo-estensioni/README.md).

## Struttura

```
com.negozio
├─ BuoniApplication                        ← classe principale, bean Clock
└─ buoni/                                  ← modulo
   ├─ GestioneBuoni                        ← porta in ingresso
   ├─ BuonoId, DettaglioBuono, StatoBuono  ← tipi delle firme
   ├─ RegolaViolataException, BuonoNonTrovatoException
   ├─ dominio/   Buono, Importo, BuonoRepository (porta in uscita)
   └─ interno/   BuoniService, BuonoController, GestoreErrori, BuonoInMemoriaAdapter
```

Percorso di una richiesta:

```
HTTP → BuonoController → GestioneBuoni → BuoniService → Buono
                                              ↓
                                       BuonoRepository ← BuonoInMemoriaAdapter
```

## 1. Il value object `Importo`

[Importo](src/main/java/com/negozio/buoni/dominio/Importo.java#L7-L20) controlla il valore nel costruttore
compatto: se l'oggetto esiste, è valido.

```java
public record Importo(BigDecimal valore) {

    public Importo {
        // obbligatorio, non negativo, al massimo due decimali
        ...
        valore = valore.setScale(2);
    }
}
```

- **Perché `setScale(2)`:** per `BigDecimal.equals`, `10` e `10.00` sono diversi. Con la scala fissa due importi
  uguali sono uguali anche per il record.
- **Immutabile:** [`meno`](src/main/java/com/negozio/buoni/dominio/Importo.java#L38-L40) restituisce un nuovo
  `Importo`.
- Il confronto usa `compareTo`, racchiuso in
  [`minoreDi` e `maggioreDi`](src/main/java/com/negozio/buoni/dominio/Importo.java#L30-L36).

Il limite dei due decimali è una scelta della soluzione, non della traccia.

## 2. L'entità `Buono`

[Buono](src/main/java/com/negozio/buoni/dominio/Buono.java#L9-L23) è la radice dell'aggregato. Il costruttore è
privato, `id` e `scadenza` sono `final`, non ci sono setter: il saldo cambia solo con `spendi`.

| Regola di business | Dove |
|---|---|
| Emissione tra 10 e 500 euro, scadenza a 12 mesi | [`emetti`](src/main/java/com/negozio/buoni/dominio/Buono.java#L25-L30) |
| Non scaduto, spesa positiva e non superiore al saldo | [`spendi`](src/main/java/com/negozio/buoni/dominio/Buono.java#L37-L48) |
| Saldo zero = esaurito | [`esaurito`](src/main/java/com/negozio/buoni/dominio/Buono.java#L57-L59) |
| Il giorno di scadenza è ancora valido | [`scadutoIl`](src/main/java/com/negozio/buoni/dominio/Buono.java#L61-L63) |
| Stato: `ESAURITO` prevale su `SCADUTO` | [`stato`](src/main/java/com/negozio/buoni/dominio/Buono.java#L50-L55) |

Due scelte da notare:

- **La data è un parametro.** `Buono` non chiama `LocalDate.now()`: la scadenza si prova senza aspettare un anno.
- **[`ricostruisci`](src/main/java/com/negozio/buoni/dominio/Buono.java#L32-L35)** serve agli adattatori e salta
  le regole di emissione: un buono già speso può avere un saldo sotto 10.

## 3. Le due porte

**In uscita:** [BuonoRepository](src/main/java/com/negozio/buoni/dominio/BuonoRepository.java#L7-L12), con
`trova` e `salva`. Sta nel dominio e dice ciò che serve, non come è fatto.

**In ingresso:** [GestioneBuoni](src/main/java/com/negozio/buoni/GestioneBuoni.java#L6-L13), con i tre casi
d'uso. Sta nel package `buoni`, cioè nell'API del modulo.

La porta in ingresso usa `BigDecimal` e non `Importo`: `Importo` è in `dominio`, quindi non è un tipo esposto dal
modulo. Per lo stesso motivo non restituisce `Buono` ma
[DettaglioBuono](src/main/java/com/negozio/buoni/DettaglioBuono.java#L6-L8), una fotografia in sola lettura.
Chi preferisce `Importo` nelle firme deve spostarlo in `buoni`: contraddice la struttura della traccia, ma è
coerente con la regola delle slide sui tipi dell'API.

## 4. Il servizio

[BuoniService](src/main/java/com/negozio/buoni/interno/BuoniService.java#L15-L40) orchestra e non decide:

```java
var buono = cerca(id);
buono.spendi(new Importo(importo), oggi());
buoni.salva(buono);
return fotografia(buono);
```

Dipende dalla porta `BuonoRepository`, non dall'adattatore. La data arriva dal
[`Clock`](src/main/java/com/negozio/BuoniApplication.java#L16-L19) tramite
[`oggi()`](src/main/java/com/negozio/buoni/interno/BuoniService.java#L55-L57).

## 5. Gli adattatori

**In ingresso:** [BuonoController](src/main/java/com/negozio/buoni/interno/BuonoController.java#L40-L55) traduce
HTTP in chiamate alla porta e usa due record propri per richiesta e risposta.

| Chiamata | Esito |
|---|---|
| `POST /buoni` `{"importo":50}` | 201 con il dettaglio |
| `POST /buoni/{id}/spese` `{"importo":20}` | 200 con il dettaglio aggiornato |
| `GET /buoni/{id}` | 200 |

Gli errori sono tradotti da
[GestoreErrori](src/main/java/com/negozio/buoni/interno/GestoreErrori.java#L13-L21): buono inesistente → 404,
regola violata → 422.

**In uscita:** [BuonoInMemoriaAdapter](src/main/java/com/negozio/buoni/interno/BuonoInMemoriaAdapter.java#L18-L30)
salva e restituisce **copie**, come farebbe un database. Se restituisse lo stesso oggetto, un servizio senza
`salva` sembrerebbe corretto e si romperebbe passando a JPA. Con le copie, togliendo `salva` dopo la spesa
fallisce [siEmetteSiSpendeESiRilegge](src/test/java/com/negozio/BuoniApiTest.java#L18-L30).

## 6. I test

| Test | Cosa verifica | Spring |
|---|---|---|
| [BuonoTest](src/test/java/com/negozio/buoni/dominio/BuonoTest.java#L14-L17) | regole di business, con le date come parametri | no |
| [BuoniApiTest](src/test/java/com/negozio/BuoniApiTest.java#L18-L56) | le tre chiamate, 404 e 422 | sì |
| [RegoleArchitetturaTest](src/test/java/com/negozio/RegoleArchitetturaTest.java#L16-L23) | il dominio non dipende da Spring né da JPA | no |

Da guardare in `BuonoTest`:
[i limiti di emissione](src/test/java/com/negozio/buoni/dominio/BuonoTest.java#L19-L34) e
[il giorno di scadenza e il successivo](src/test/java/com/negozio/buoni/dominio/BuonoTest.java#L81-L100).

Per vedere rossa la regola di architettura basta annotare `Buono` con `@Component`.

## Errori frequenti

- Controlli sul saldo nel servizio o nel controller, con `Buono` ridotto a getter e setter.
- Restituire `Buono` dalla porta in ingresso: l'aggregato esce dal modulo.

## Non incluso

Il servizio non è transazionale e non c'è controllo di concorrenza: due spese contemporanee sullo stesso buono
possono sovrascriversi. Servono `@Transactional` e un blocco, per esempio `@Version` (tema di MG5).
