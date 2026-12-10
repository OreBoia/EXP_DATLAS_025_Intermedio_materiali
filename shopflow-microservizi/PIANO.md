# ShopFlow – piano MG6: dal monolite modulare ai microservizi

**Stato: realizzato il 04/12/2026** (vedi "Esito delle verifiche" in fondo).

Piano per costruire, a partire da una copia di ShopFlow, il codice delle slide MG6
(`../MG6_lun-2026-12-07_Microservizi/01_slide_microservizi-quando-e-come.md`), nella stessa forma di `PIANO.md`:
codice che compila, test verdi, scelte annotate dove le slide non coincidono con il codice.

## Obiettivo e perimetro

Lo stato di ShopFlow **alla fine di MG6**: il modulo `magazzino` estratto in `inventory-service` (Strangler Fig, un
modulo alla volta), il resto in `order-service`, un registro Eureka, un database per servizio.

| Livello slide | Cosa entra nel progetto |
|---|---|
| Base | `inventory-service` con `ArticoliController`; in `order-service` `InventoryClient` `@HttpExchange` + `ScaricoMagazzinoHttp` che implementa la porta `ScaricoMagazzino` (invariata); URL da variabile d'ambiente |
| Intermedio | `registry` (Eureka server), client Eureka nei due servizi, chiamata per nome logico con `@LoadBalanced`, database `orders` e `inventory` separati, Actuator con probe |
| Avanzato | porta di lettura `DisponibilitaMagazzino` con `@Retryable` + `@ConcurrencyLimit`; test con `MockRestServiceServer` e con `@MockitoBean`; log strutturati ECS e trace ID tra i due servizi |

**Fuori perimetro:** `payment-service` (resta il modulo `pagamenti` dentro `order-service`; diventa servizio in MG9),
messaggi tra servizi (MG7), OAuth2 (MG8), saga e outbox (MG9), circuit breaker (fuori dal corso).

## Dove

- `shopflow/` **non viene toccato**: è lo stato a fine MG5 e il punto di confronto "prima".
- Nuova cartella sorella `shopflow-microservizi/`, con un `pom.xml` aggregatore (solo `<modules>`, per lanciare
  `./mvnw verify` su tutto) e un progetto Spring Boot indipendente per servizio:

```
shopflow-microservizi/
 ├─ pom.xml              aggregatore: registry, order-service, inventory-service
 ├─ compose.yaml         un PostgreSQL 17 con due database (orders, inventory) + script di init
 ├─ docker/init-db.sql   CREATE DATABASE orders; CREATE DATABASE inventory;
 ├─ scripts/prova.sh     curl del flusso completo (201, 409, 422, servizio giù)
 ├─ registry/            @EnableEurekaServer, porta 8761
 ├─ order-service/       porta 8081, database orders  (ordini + pagamenti + comune)
 └─ inventory-service/   porta 8082, database inventory (ex modulo magazzino)
```

- Ogni servizio ha il suo `spring-boot-starter-parent` 4.1.2 e il suo `mvnw`: si costruisce e si rilascia da solo.
- **Nessuna libreria condivisa** tra servizi (sarebbe un monolite distribuito): `Denaro`, `Result` e i DTO del contratto
  sono copiati dove servono, come chiede anche MG9 ("ogni servizio ha la propria copia dei tipi").
- Porte e nomi allineati a MG8/MG9, che usano già `order-service` su `localhost:8081` e il database `orders`.

## Versioni (verificate su Maven Central il 04/12/2026)

| Componente | Versione | Verifica |
|---|---|---|
| Spring Boot | 4.1.2 (come `shopflow/`) | — |
| Spring Cloud | **2025.1.5** (slide: 2025.1.2, stessa linea) | `spring-cloud-commons` 5.0.2 e 5.0.5 dichiarano compatibili `4.0.x` e `4.1.x`. **2026.0.0 accetta solo `4.2.x`**: non usarlo con Boot 4.1 |
| Spring Modulith | 2.1.3 (solo `order-service`, per il registro eventi di MG5) | come `PIANO.md` |
| PostgreSQL | 17 | come `compose.yaml` attuale |

## Fasi di lavoro

Ogni fase finisce con `./mvnw verify` verde e un avvio reale provato con `curl`.

### Fase 0 – Scheletro
1. Creare `shopflow-microservizi/` con aggregatore, `compose.yaml` (un PostgreSQL, due database) e script di init.
2. In ciascun servizio: `spring.docker.compose.file=../compose.yaml` e
   `spring.docker.compose.lifecycle-management=start-only`. Con il default (`start-and-stop`) fermare un servizio
   spegnerebbe il database anche all'altro.

### Fase 1 – Base: estrarre `magazzino` in `inventory-service` (i 5 passi della slide)
**inventory-service**
1. Nuovo progetto (`webmvc`, `data-jpa`, `validation`, `actuator`, `postgresql`), `spring.application.name=inventory-service`.
2. Spostare senza modifiche `ArticoloEntity` (con `@Version`), `ArticoloJpaRepository`, `DatiDemo`, `ScaricoService`
   (non implementa più `ScaricoMagazzino`: la porta appartiene a `ordini`). `StockInsufficienteException` diventa
   un'eccezione propria del servizio.
3. Aggiungere `ScaricoConRetry` (MG5 Avanzato): ora lo scarico è una transazione a sé, quindi il retry sul `@Version`
   va qui (vedi scelta 3).
4. Aggiungere `ArticoliController` su `/api/articoli`: `POST /{sku}/scarico` → 204, `GET /{sku}/giacenza` → 200;
   sku sconosciuto → **404**, stock insufficiente → **409**, retry del lock esauriti → **503** (scelta 2).
5. `PreparaSpedizione` / `spedizioni_da_preparare`: si spostano in `inventory-service`, ma l'evento `OrdineConfermato`
   non può più arrivare da un altro processo (scelta 4).

**order-service**
1. Copia di `shopflow/` senza il package `magazzino`.
2. `ordini/client`: `InventoryClient` (`@HttpExchange("/api/articoli")`) + `ClientConfig` con
   `@ImportHttpServices(group = "inventory")`; `spring.http.serviceclient.inventory.base-url=${INVENTORY_URL:http://localhost:8082}`,
   connect-timeout 1s, read-timeout 2s.
3. `ScaricoMagazzinoHttp implements ScaricoMagazzino`: 409 → `StockInsufficienteException`, 404 →
   `IllegalArgumentException` (il client di ShopFlow continua a ricevere 400 come oggi), 5xx/timeout → nuova
   `MagazzinoNonDisponibileException` in `ordini.spi`, tradotta in **503** da `ErroriOrdineHttp`.
4. `CreaOrdineService` **non cambia**. `CreaOrdineConRetry` si toglie (scelta 3).
5. `MagazzinoClient` / `MagazzinoGateway` di MG2 si tolgono: li sostituisce `InventoryClient` (scelta 1).
6. `ArchitetturaTest`: moduli attesi `comune`, `ordini`, `pagamenti`; `allowedDependencies` di `magazzino` sparisce.

### Fase 2 – Intermedio: registro e database per servizio
1. `registry`: `spring-cloud-starter-netflix-eureka-server`, `@EnableEurekaServer`, porta 8761, non si registra.
2. `inventory-service` e `order-service`: `spring-cloud-starter-netflix-eureka-client`,
   `eureka.client.service-url.defaultZone=${EUREKA_URL:http://localhost:8761/eureka}`,
   `management.endpoint.health.probes.enabled=true`.
3. `order-service`: `InventoryClientConfig` con `@LoadBalanced RestClient.Builder` e `baseUrl("http://inventory-service")`
   **al posto di** `ClientConfig` (non tutti e due). Timeout nel codice (scelta 5).
4. Profilo `lab` con i tempi Eureka ridotti (5/15/5 s) per mostrare in aula un'istanza che sparisce.
5. Verificare: due istanze di `inventory-service` (porte 8082 e 8083) ricevono le chiamate a turno.

### Fase 3 – Avanzato: lettura resiliente
1. `ordini.spi.DisponibilitaMagazzino` + `DisponibilitaMagazzinoHttp` con `@Retryable` (`ResourceAccessException`,
   `503`; `maxRetries = 2`, `delay = 200`, `multiplier = 2`) e `@ConcurrencyLimit(10)`.
   `ResilienzaConfig` con `@EnableResilientMethods` c'è già in `comune`.
2. Dove usarla: controllo di disponibilità **prima** di aprire la transazione, in un `CreaOrdine` esterno non
   transazionale (prende il posto di `CreaOrdineConRetry` come `@Primary`). Così la lettura remota non tiene occupata
   una connessione al database, come raccomanda la slide.
3. Lo scarico (`POST`) **non** ha retry: senza chiave di idempotenza scaricherebbe due volte (MG7/MG9).

### Fase 4 – Osservabilità minima
1. In tutti i servizi: `logging.structured.format.console=ecs`, Actuator, Micrometer Tracing
   (`management.tracing.sampling.probability=1.0`).
2. Prova: un `POST /api/ordini` produce righe con lo **stesso `traceId`** in `order-service` e `inventory-service`.
   Va verificato con il client `@LoadBalanced` (scelta 5).

### Fase 5 – Test, documentazione, confronto
| Test | Servizio | Cosa verifica |
|---|---|---|
| `ScaricoMagazzinoHttpTest` | order | `MockRestServiceServer`: 409 → `StockInsufficienteException`, 404 → 400, 503/timeout → `MagazzinoNonDisponibile` |
| `DisponibilitaRetryTest` | order | `@SpringBootTest` + `@MockitoBean InventoryClient`: 3 tentativi, nessun retry su 4xx |
| `ArchitetturaTest` | order | `verify()` con tre moduli, dominio senza framework |
| `FlussoOrdineTest`, `CreaOrdineServiceTest` | order | adattati: `ScaricoMagazzino` sostituita con un `@MockitoBean` (il magazzino non è più nel processo) |
| `ArticoliControllerTest` | inventory | `@WebMvcTest`: 204, 404, 409, 503 (il contratto lato server) |
| `ScaricoConRetryTest` | inventory | Testcontainers: due scarichi concorrenti, `@Version` + retry, giacenza mai negativa |
| `OrdineControllerVersioniTest`, `DenaroTest`, `OrdineTest`, `AuditAspectTest` | order | invariati (salvo il percorso, scelta 6) |

- `README.md` di `shopflow-microservizi/` con avvio in quattro terminali (compose, registry, inventory, order) e `scripts/prova.sh`.
- Riportare nel materiale MG6 le scelte qui sotto (come fatto per MG3–MG5 in `PIANO.md`).

## Scelte dove le slide (o il codice esistente) non coincidono

1. **Due client per lo stesso magazzino.** `shopflow/` ha già `MagazzinoClient` (MG2: `/giacenze`, `/riserve`,
   porta 8081, "anticipa MG6"), ma MG6 usa `InventoryClient` (`/api/articoli/{sku}/scarico|giacenza`, porta 8082).
   Nel progetto resta solo `InventoryClient`; la lezione di `MagazzinoGateway` (errori HTTP → errori di dominio) vive
   in `ScaricoMagazzinoHttp`. La porta 8081 passa a `order-service`, come in MG8/MG9.
2. **409 ambiguo.** La slide propone 409 *o* 503 quando i retry sul lock ottimistico finiscono, ma `order-service`
   traduce ogni 409 in "stock insufficiente". Nel progetto: lock esaurito → **503** (errore transitorio), così 409
   significa solo "stock insufficiente".
3. **`CreaOrdineConRetry` diventa pericoloso.** In `shopflow/` ripete l'intero caso d'uso su
   `ObjectOptimisticLockingFailureException`. Dopo l'estrazione quell'eccezione nasce in `inventory-service`; se un retry
   esterno ripetesse il caso d'uso, rifarebbe anche il `POST` di scarico: **doppio scarico**. Il retry sul `@Version`
   si sposta in `inventory-service` (`ScaricoConRetry`, come nella slide).
4. **`OrdineConfermato` non attraversa la rete.** In `shopflow/` `magazzino` lo riceve con `@TransactionalEventListener`.
   In MG6 non c'è ancora un broker: `order-service` continua a pubblicarlo (registro Modulith), ma nessuno lo riceve
   e le spedizioni da preparare restano ferme. È il gancio esplicito per MG7, non una dimenticanza: va detto in aula.
   (Alternativa scartata: una chiamata HTTP dopo il commit, che reintrodurrebbe l'accoppiamento che MG7 toglie.)
5. **Timeout e trace ID con il client `@LoadBalanced`.** La slide costruisce il builder con `RestClient.builder()`:
   così si perdono sia le proprietà `spring.http.serviceclient.*` (la slide lo dice) sia, probabilmente, la
   strumentazione di Micrometer che propaga il `traceId` (la slide dice invece che si propaga "come nell'esempio
   Intermedio"). Da verificare in Fase 4; se il trace ID non passa, costruire il builder `@LoadBalanced` partendo dal
   configuratore di Boot (`RestClientBuilderConfigurer`) e correggere la slide. Da verificare anche se Spring Cloud
   2025.1 permette la discovery direttamente sui gruppi di `@ImportHttpServices`: eviterebbe il client a mano.
6. **Percorso degli ordini.** `shopflow/` espone `/ordini`, MG8/MG9 usano `/api/ordini`. Nel progetto `/api/ordini`,
   coerente con `/api/articoli`; i test di versionamento cambiano solo l'URL.
7. **Transazione che non copre più lo scarico.** `@Transactional` di `CreaOrdineService` resta, ma ora copre solo
   `orders`: se lo scarico riesce e poi il pagamento è rifiutato, l'ordine va in rollback e **il magazzino resta
   scaricato**. Il comportamento si lascia così (la slide lo dichiara, si risolve in MG9) e `scripts/prova.sh`
   lo mostra con l'ordine oltre 1000 EUR: è la prova più efficace del perché servono le saga.
8. **Schema del database.** Lo step 4 della slide parla di uno script di migrazione; in MG5 e MG9 si usa `ddl-auto` in
   sviluppo. Nel progetto `ddl-auto` in entrambi i servizi (con `update`, non `create`, così i dati sopravvivono ai
   riavvii mentre si prova Eureka), Flyway rimandato come in `PIANO.md`.

## Emerso durante la costruzione

9. **Il client `@LoadBalanced` della slide rompe Eureka.** Con quello come unico `RestClient.Builder`, lo usa anche il
   client Eureka: cerca un servizio di nome `localhost` (`No instances available for localhost`) e `order-service` non
   si registra. Riprodotto con il codice esatto della slide. Correzione: un secondo builder `@Primary` non bilanciato.
10. **Trace ID (scelta 5 confermata).** Con `RestClient.builder()` l'header `traceparent` non parte. Correzione:
    costruire entrambi i builder con `RestClientBuilderConfigurer`.
11. **Alternativa più semplice, non adottata.** Spring Cloud Commons 5.0 contiene
    `LoadBalancerRestClientHttpServiceGroupConfigurer`: con `base-url=lb://inventory-service` un gruppo
    `@ImportHttpServices` dovrebbe usare la discovery senza builder a mano (non provato). Si è rimasti sulla slide.
12. **Compose e due database.** Senza l'etichetta `org.springframework.boot.ignore` il supporto Docker Compose di Boot
    ricaverebbe dal container un'unica connessione, al posto di `spring.datasource.url`.
13. **Nessuna istanza registrata.** Il LoadBalancer lancia `IllegalStateException`, non un'eccezione di `RestClient`:
    l'adattatore la traduce in 503.
14. **Traduzione degli errori fuori dal retry.** La lettura con `@Retryable` sta in `LetturaGiacenza`;
    `DisponibilitaMagazzinoHttp` traduce le eccezioni dopo l'ultimo tentativo.
15. **Tempi di Eureka.** Con il profilo `lab` un'istanza chiusa di forza sparisce dopo circa 36 s, non 15: il server
    aspetta circa il doppio della scadenza. Anche il LoadBalancer ha una cache (35 s di default).
16. **Rotazione e due istanze.** GET e POST di ogni ordine si alternano: con ordini di una riga tutte le POST vanno
    alla stessa istanza.

## Esito delle verifiche (04/12/2026)

| Verifica | Esito |
|---|---|
| `./mvnw verify` dalla radice | 46 test verdi (registry 1, inventory 8, order 37) |
| Spring Cloud 2025.1.5 con Boot 4.1.2 | parte |
| Registrazione su Eureka | `ORDER-SERVICE` e `INVENTORY-SERVICE` UP (dopo la correzione 9) |
| Flusso reale | 201; esaurito 409; sconosciuto 400; oltre 1000 EUR 422 con giacenza diminuita |
| Magazzino chiuso di forza | 503 in 0,6 s (retry); senza istanze registrate, 503 immediato |
| Due istanze | 4 scarichi su 8082 e 4 su 8083 (ordini con due righe) |
| Stesso `traceId` nei due servizi | sì |
| Database separati | `orders`: ordini, righe_ordine, tentativi_pagamento, event_publication*; `inventory`: articoli, spedizioni_da_preparare |
