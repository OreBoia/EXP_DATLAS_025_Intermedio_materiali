# Soluzione Progetto, estensioni — Buoni regalo

Parte dalla [soluzione base](../buoni-regalo/README.md), dove sono spiegati dominio, porte e controller, e svolge
le due estensioni facoltative:

1. adattatore JPA (H2) al posto di quello in memoria;
2. modulo `notifiche` che ascolta l'evento `BuonoEsaurito`, con verifica dei confini.

Per lanciare i test: `./mvnw test` (22 verdi). Per le differenze, dalla cartella `soluzioni/04_buoni-regalo/`:

```bash
diff -r --exclude=target buoni-regalo/src buoni-regalo-estensioni/src
```

## Cosa cambia

| File | Modifica |
|---|---|
| [pom.xml](pom.xml) | aggiunge Spring Data JPA, H2 e Spring Modulith |
| [application.properties](src/main/resources/application.properties#L3-L5) | configurazione JPA |
| `BuonoInMemoriaAdapter` | sostituito da entità, repository Spring Data e adattatore JPA |
| [BuoniService](src/main/java/com/negozio/buoni/interno/BuoniService.java#L38-L47) | pubblica l'evento (estensione 2) |
| [BuonoEsaurito](src/main/java/com/negozio/buoni/BuonoEsaurito.java#L3-L5) | nuovo evento |
| [AvvisoBuonoEsaurito](src/main/java/com/negozio/notifiche/interno/AvvisoBuonoEsaurito.java#L9-L19) | nuovo modulo `notifiche` |
| [ArchitetturaTest](src/test/java/com/negozio/ArchitetturaTest.java#L8-L13), [NotificheTest](src/test/java/com/negozio/NotificheTest.java#L25-L35) | nuovi test |

Il package `buoni/dominio` è **identico**.

## Estensione 1 — Da memoria a JPA

[BuonoEntity](src/main/java/com/negozio/buoni/interno/BuonoEntity.java#L14-L38) è il modello del database,
separato da quello di dominio:

```java
static BuonoEntity da(Buono buono) { ... }      // dominio → database

Buono inDominio() {                             // database → dominio
    return Buono.ricostruisci(new BuonoId(id), new Importo(saldo), scadenza);
}
```

- `BuonoId` e `Importo` diventano `UUID` e `BigDecimal`: i value object non hanno bisogno di annotazioni JPA.
- `inDominio` usa `ricostruisci`, perché un buono letto dal database non è una nuova emissione.
- `new Importo(saldo)` riapplica controlli e scala a due decimali.

[BuonoJpaRepository](src/main/java/com/negozio/buoni/interno/BuonoJpaRepository.java#L6-L7) è l'interfaccia
Spring Data; [BuonoJpaAdapter](src/main/java/com/negozio/buoni/interno/BuonoJpaAdapter.java#L10-L28) implementa
la porta `BuonoRepository`:

```java
public Optional<Buono> trova(BuonoId id) {
    return jpa.findById(id.valore()).map(BuonoEntity::inDominio);
}

public void salva(Buono buono) {
    jpa.save(BuonoEntity.da(buono));
}
```

Tutte e tre le classi sono package-private. La sostituzione non richiede modifiche al dominio né al servizio:
l'adattatore cambia, la porta no. Il `salva` esplicito dopo la spesa, già presente nella versione base, qui è
indispensabile.

## Estensione 2 — Evento e modulo `notifiche`

**L'evento.** [BuonoEsaurito](src/main/java/com/negozio/buoni/BuonoEsaurito.java#L3-L5) sta nel package radice di
`buoni`, quindi fa parte della sua API. Contiene solo il `BuonoId`.

**La pubblicazione.** In [BuoniService.spendi](src/main/java/com/negozio/buoni/interno/BuoniService.java#L38-L47):

```java
buoni.salva(buono);
if (buono.esaurito()) {
    eventi.publishEvent(new BuonoEsaurito(id));
}
```

L'evento parte dopo il salvataggio. È il buono a dire se è esaurito; il servizio non confronta il saldo e non sa
chi ascolta. È l'unica modifica al servizio.

**L'ascolto.** [AvvisoBuonoEsaurito](src/main/java/com/negozio/notifiche/interno/AvvisoBuonoEsaurito.java#L15-L18)
riceve l'evento con `@EventListener` e simula l'avviso scrivendo nel log.

```
notifiche ──► buoni.BuonoEsaurito        buoni ──✗──► notifiche
```

`@EventListener` è sincrono: il listener viene eseguito durante la chiamata a `publishEvent`. Un
`@TransactionalEventListener` con le impostazioni predefinite qui non scatterebbe, perché il servizio non apre
una transazione che comprenda la pubblicazione.

## I test nuovi

**[ArchitetturaTest](src/test/java/com/negozio/ArchitetturaTest.java#L8-L13)** esegue `verify()`. Se
`notifiche` usa `buoni.dominio.Buono` il test fallisce:

```
Module 'notifiche' depends on non-exposed type com.negozio.buoni.dominio.Buono within module 'buoni'!
```

**[NotificheTest](src/test/java/com/negozio/NotificheTest.java#L25-L35)** passa dalla porta `GestioneBuoni` e
controlla che:

- dopo una spesa parziale non ci siano eventi;
- quando il saldo arriva a zero ci sia esattamente un `BuonoEsaurito`, con l'id giusto (`@RecordApplicationEvents`);
- il listener abbia scritto il messaggio nel log (`OutputCaptureExtension`).

## Non incluso

Come nella versione base, il servizio non è transazionale e non c'è controllo di concorrenza. Servono
`@Transactional` e un blocco, per esempio `@Version` (tema di MG5). Introducendo la transazione va deciso anche
quando eseguire il listener, per esempio dopo il commit.
