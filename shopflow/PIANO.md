# ShopFlow – piano di costruzione

Progetto fil rouge del corso EXP_DATLAS_025 (Java e Spring Boot Intermedio), ricostruito a partire dalle slide
in `../EXP_DATLAS_025_Intermedio_materiali`. Il materiale non indicava dove fosse il codice: questo progetto nasce qui.

## Obiettivo e perimetro

Lo stato di ShopFlow **alla fine di MG5**: un monolite modulare su Java 25 + Spring Boot 4.1.2, che contiene
il codice delle slide MG1–MG5 in una forma che compila e ha i test verdi.

| Giornata | Cosa entra nel progetto |
|---|---|
| MG1 | `Denaro`, `StatoOrdine` (sealed), `Result`, `ErroreOrdine` |
| MG2 | starter modulari, versionamento API v1/v2 su `GET /ordini/{id}`, client `@HttpExchange` `MagazzinoClient` con `@NullMarked`, `@MockitoBean`, Jackson 3 |
| MG3 | moduli `ordini`, `magazzino`, `pagamenti` (+ `comune`), porte e adattatori, aggregato `Ordine`, `spi` con `@NamedInterface`, test Modulith `verify()` e regola ArchUnit |
| MG4 | `TempiAspect`, `@Audited` + `AuditAspect`, `@Retryable`/`@ConcurrencyLimit` su `MagazzinoGateway`, evento `OrdineConfermato` dopo il commit |
| MG5 | `CreaOrdineService` transazionale con scarico magazzino, `RegistroTentativi` `REQUIRES_NEW`, `@Version` su `ArticoloEntity`, `CreaOrdineConRetry`, registro eventi Spring Modulith (JPA) |

**Fuori perimetro (passi successivi):** MG6 (estrazione in `order-service`/`inventory-service`, Eureka), MG7 (Kafka,
ActiveMQ), MG8 (OAuth2/sicurezza), MG9 (saga e outbox). Lì ShopFlow diventa più servizi: vanno costruiti a parte.

## Versioni (verificate su Maven Central il 23/11/2026)

| Componente | Versione | Fonte della verifica |
|---|---|---|
| Spring Boot | 4.1.2 (esiste anche 4.1.3; 4.2.0 è GA) | `maven-metadata.xml` di `spring-boot-starter-parent` |
| Spring Framework | 7.0.10 | BOM `spring-boot-dependencies-4.1.2.pom` |
| Hibernate ORM | **7.4.13.Final** | BOM `spring-boot-dependencies-4.1.2.pom` (`hibernate.version`) |
| Jackson | 3.1.7 (BOM) | idem |
| Testcontainers | 2.0.5 | idem |
| Spring Modulith | 2.1.3 (le slide dicono 2.1.0: stessa linea, patch più recente; 2.1.x è costruito su Boot 4.1.x) | pom di `spring-modulith-core-2.1.3` |
| ArchUnit | 1.4.2 (slide: "1.4.1 o successivo") | `maven-metadata.xml` di `archunit-junit5` |
| Java | 25 | JDK installato: 25.0.5.1 |
| Database | PostgreSQL (MG5: "meglio un PostgreSQL vero con Testcontainers") | slide MG5, MG7, MG9 |

Starter verificati esistenti in 4.1.2: `spring-boot-starter-webmvc`, `-restclient`, `-webmvc-test`, `-aspectj`,
`-data-jpa`, `-data-jpa-test`, `-validation`, `spring-boot-testcontainers`, `spring-boot-resttestclient`.

## Struttura

```
com.shopflow
 ├─ ShopFlowApplication
 ├─ comune/      Denaro, Result (modulo OPEN: usato da tutti)
 ├─ ordini/      API: CreaOrdine, OrdineId, RichiestaOrdine, OrdineConfermato, StatoOrdine, ErroreOrdine
 │   ├─ spi/     ScaricoMagazzino, StockInsufficienteException (@NamedInterface "spi")
 │   ├─ client/  MagazzinoClient @HttpExchange (@NullMarked) + MagazzinoGateway (MG2, MG4)
 │   ├─ dominio/ Ordine, RigaOrdine, OrdineRepository
 │   └─ interno/ servizi, adattatori JPA e REST, aspect
 ├─ magazzino/   implementa ordini.spi.ScaricoMagazzino; ascolta OrdineConfermato
 └─ pagamenti/   API: Pagamenti, PagamentoRifiutatoException; gestore simulato
```

## Scelte dove le slide non coincidono (da riportare nel materiale)

1. **Dipendenze di `magazzino`.** MG3 Avanzato dichiara `allowedDependencies = "ordini::spi"`, ma MG4/MG5 fanno ascoltare a
   `magazzino` l'evento `OrdineConfermato`, che sta nel package radice di `ordini`. Con la sola `ordini::spi`
   `verify()` fallirebbe. Nel progetto: `allowedDependencies = {"ordini", "ordini::spi", "comune"}`.
2. **Tipo di `OrdineId`.** MG3 usa `OrdineId.nuovo()` (id creato dal dominio), MG2 usa `long id` e `/ordini/42`.
   Nel progetto `OrdineId` incapsula un `UUID`; gli esempi `curl` usano un UUID.
3. **Chi pubblica `OrdineConfermato` e cosa fa il listener.** MG5 Base scarica lo stock *alla creazione* dell'ordine,
   nella stessa transazione; MG4 Avanzato ha un `ConfermaOrdineService` separato e fa riservare lo stock al listener.
   Nel progetto l'evento lo pubblica `CreaOrdineService` dopo il pagamento (come in MG3 Base), non c'è un
   `ConfermaOrdineService`, e per non scaricare due volte il listener di magazzino registra una "spedizione da
   preparare" (idempotente per ordine).
4. **`richiesta.id()` in MG5 Intermedio.** `RichiestaOrdine` non ha un id (MG3): nel progetto si usa `ordine.id()`.
5. **Schema del database.** Come in MG5: tabelle create da `spring.jpa.hibernate.ddl-auto` (anche `event_publication`).
   Niente Flyway per ora.
6. **`CreaOrdine` e il pagamento.** MG3 dichiara `OrdineId esegui(RichiestaOrdine)`; MG5 Intermedio aggiunge
   `throws PagamentoRifiutatoException`. Nel progetto la porta dichiara l'eccezione, quindi `ordini` dipende da `pagamenti`.
7. **`CreaOrdineConRetry`** (MG5 Avanzato) è l'implementazione `@Primary` di `CreaOrdine` usata dal controller.
   `ScaricoConRetry` non c'è: MG5 stesso spiega che, quando lo scarico è dentro la transazione dell'ordine, il retry va
   attorno all'intero caso d'uso.

## Esito delle verifiche (23/11/2026, `./mvnw verify`: 29 test, tutti verdi)

| Verifica | Esito |
|---|---|
| Hibernate con Boot 4.1.2 | `hibernate-core` **7.4.13.Final** (`dependency:tree`) |
| Spring Framework con Boot 4.1.2 | **7.0.10** (il riferimento MG2 dice 7.0.8) |
| Versione API non supportata (`X-API-Version: 9.9`) | **400**, senza codice scritto a mano (test + `curl`) |
| `creatoIl` con Jackson 3 | stringa ISO-8601 (`2026-11-23T14:30:00Z`) |
| Starter di test per `RestTestClient` | non esiste uno starter: modulo `spring-boot-resttestclient`, annotazione `org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient` |
| `@Retryable(maxRetries = 3)` | 4 tentativi in tutto. **Attenzione:** se il server chiude la connessione senza risposta, il client HTTP del JDK ripete da solo la GET, e il server riceve 8 richieste |
| `@RequestParam @Nullable` (MG2) | funziona così come scritto: con `null` il parametro non viene inviato |
| `ApplicationModules.verify()` | verde con `allowedDependencies = {"ordini", "ordini::spi", "comune"}` |
| ArchUnit 1.4.2 su Java 25 | verde |
| Rollback (MG5) con PostgreSQL 17 in Testcontainers | stock insufficiente → nessun ordine; pagamento rifiutato → nessun ordine, tentativo salvato (`REQUIRES_NEW`) |
| Registro eventi Modulith, `completion-mode=archive` | evento completato spostato in `event_publication_archive` |
| Avvio reale con `compose.yaml` | parte, carica gli articoli demo, `curl` v1/v2/409/422 come atteso |
| `ProblemDetail.instance` in Framework 7.0 | ancora riempito in automatico (`"instance":"/ordini"`): coerente con la voce 3.8 del riferimento (cambia in 7.1) |

## Verifiche previste (risolvono le voci [?] del riferimento MG2, sezione 5.6)

- `./mvnw dependency:tree | grep hibernate-core` → atteso 7.4.13.Final
- test: versione API non supportata → 400 (voce 2)
- test: `creatoIl` serializzato in ISO-8601 con Jackson 3 (voce 7, parziale)
- nome dello starter di test per `RestTestClient` (voce 4)
- `@Retryable` del Framework: conteggio tentativi (`maxRetries = 3` → 4 chiamate) (voce 6)
- `ApplicationModules.verify()` verde, regola ArchUnit verde con Java 25
- rollback reale con PostgreSQL in Testcontainers (MG5)

## Come si avvia

```bash
docker compose up -d          # PostgreSQL su localhost:5432 (db/utente/password: shopflow)
./mvnw spring-boot:run
./mvnw verify                 # i test d'integrazione richiedono Docker
```
