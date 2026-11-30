# MG2 – Esercizio finale "Migrare ShopFlow da 3.5 a 4.1.2": guida per il docente

**Non distribuire agli studenti.** Contiene la soluzione, le trappole inserite apposta e ciò che è stato (e non è stato) verificato.

## 1. Cosa c'è e dove

| Cosa | Dove |
|---|---|
| Progetto di partenza (Spring Boot 3.5.16, 35 test verdi) | `shopflow-boot35/` (accanto a `shopflow/`, che è il progetto 4.1.2 a fine MG5) |
| Traccia per lo studente, passo per passo | `shopflow-boot35/ESERCIZIO.md` |
| Script che fotografa il contratto HTTP prima/dopo | `shopflow-boot35/scripts/cattura-contratto.sh` |
| Soluzione completa (Fase A + Fase B) come patch | `03_soluzione-docente_migrazione-shopflow.patch` (questa cartella) |
| Rimando in fondo alle slide | sezione "Laboratorio finale" di `01_slide-laboratorio_...md` |

Applicare la soluzione a una copia pulita del progetto:

```bash
cp -r shopflow-boot35 /tmp/soluzione && cd /tmp/soluzione
git apply -p1 /percorso/03_soluzione-docente_migrazione-shopflow.patch
./mvnw clean verify          # 35 test verdi, 0 warning di deprecazione
```

(`patch` non è installato su tutte le macchine: `git apply` funziona anche fuori da un repository.)

## 2. Che cosa è stato verificato (eseguito davvero, 23/11/2026)

| Verifica | Esito |
|---|---|
| `shopflow-boot35`: `./mvnw verify` su Boot 3.5.16 (Docker/Testcontainers, PostgreSQL 17) | **35 test verdi** |
| Versioni 3.5: Framework / Hibernate / Jackson / Spring Retry / Testcontainers / Modulith / Tomcat | 6.2.19 / 6.6.53.Final / 2.21.4 / 2.0.13 / 1.21.4 / 1.4.14 / 10.1.55 |
| Warning di deprecazione sulla 3.5 | 4, tutti `@MockBean` (2 file) |
| Cambio del solo `parent` a 4.1.2 | Maven si ferma: 4 dipendenze senza versione (`starter-aop`, `spring-retry`, `testcontainers junit-jupiter` e `postgresql`) |
| Dopo il `pom.xml`: errori di compilazione di produzione | 7 file (`ResilienzaConfig`, `RegistroAudit`, `DenaroJson`, `JsonConfig`, `ClientConfig`, `MagazzinoGateway`, `CreaOrdineConRetry`) |
| Fase A completa (nessuna novità adottata) | **35 test verdi**; versioni: Framework 7.0.10, Hibernate 7.4.13.Final, Jackson 3.1.7, Testcontainers 2.0.5, Modulith 2.1.3, Tomcat 11.0.27 |
| Fase A + B (versionamento nativo, `RestTestClient`) | **35 test verdi, 0 warning** (`-Dmaven.compiler.showDeprecation=true`) |
| `properties-migrator` su 4.1.2 | segnala `spring.dao.exceptiontranslation.enabled` → `spring.persistence.exceptiontranslation.enabled` |
| Avvio reale su 4.1.2 + `diff` del contratto (Fase A) | 2 differenze (vedi §4, voce 3) |
| Avvio reale su 4.1.2 + `diff` del contratto (Fase B) | le stesse 2 + `X-API-Version: 9.9`: da `200` a `400` |
| Patch di soluzione applicata a una copia pulita di `shopflow-boot35` | l'albero risultante è identico alla copia migrata |

### Cosa NON è stato verificato

- **La ricetta OpenRewrite `UpgradeSpringBoot_4_0` non è stata eseguita**: nell'ambiente in cui ho preparato l'esercizio
  l'esecuzione non è stata consentita. La traccia (Passo 2) quindi chiede agli studenti di *osservare e annotare* cosa
  fa, senza anticipare l'esito, e permette di saltarla. **Provatela voi su una copia prima della lezione**: cambia quali
  passi 3–8 resteranno da fare a mano, e a quale versione porta il `parent` (il nome dice 4.0).
- I tempi (3 ore in tutto) sono **stime**, non misure su studenti.
- Il progetto è stato provato solo con JDK 25 su Linux, Docker.

## 3. Le trappole inserite apposta

Ogni passo dell'esercizio fa incontrare una voce delle slide in forma reale. Tutte verificate come descritto.

| Trappola | Dove | Sintomo reale | Concetto delle slide |
|---|---|---|---|
| Starter e BOM | `pom.xml` | Maven si ferma: "version is missing" ×4 | Starter modulari; niente più `starter-aop`; Testcontainers 2 |
| Codice Jackson 2 | `RegistroAudit`, `DenaroJson`, `JsonConfig` | `package com.fasterxml.jackson.databind does not exist` | Jackson 3, `@JacksonComponent`, eccezione non controllata |
| **Mapper creato a mano** con date | `RegistroAudit` + `RegistroAuditTest` | `"quando":1795444200.000000000` diventa `"quando":"2026-11-23T14:30:00Z"` | "Contratto JSON che cambia senza che nessuno se ne accorga" |
| Mapper di Boot invariato | `ContrattoJsonTest` | resta verde: Boot configura già le date ISO anche in 3.5 | Differenza tra mapper di Boot e mapper a mano |
| `maxAttempts` ≠ `maxRetries` | `MagazzinoGateway`, `CreaOrdineConRetry` | con `maxRetries = 4` falliscono 2 test di `MagazzinoGatewayTest`: 5 chiamate invece di 4 e 10 invece di 8 | Resilienza Framework 7 |
| **Proprietà custom nel test** | `MagazzinoGatewayTest` (`@DynamicPropertySource`) | tutti e 6 i test falliscono: il client punta a `localhost:8081` | "Una proprietà non riconosciuta non fa fallire l'avvio" |
| Proprietà rinominata | `application.properties` | nessun errore: solo `properties-migrator` la mostra | `spring-boot-properties-migrator` |
| `@MockBean` | 2 test | 4 warning sulla 3.5; errore di compilazione sulla 4.1 | `@MockitoBean` |
| `TestRestTemplate` | `FlussoOrdineTest` | cambia package, serve `spring-boot-resttestclient` + `@AutoConfigureTestRestTemplate` | Test: `RestTestClient` |
| `@WebMvcTest` | `OrdineControllerVersioniTest` | `org.springframework.boot.test.autoconfigure.web.servlet does not exist` | Starter di test modulari |
| **`ProblemDetail`** | errori 409/422 | `type` sparisce, cambia l'ordine dei campi (solo il confronto prima/dopo lo mostra) | Verificare il contratto a runtime, non solo i test |
| Versione API sconosciuta | `OrdineController` (`headers=`) | su 3.5 `9.9` riceve la v1 con `200`; con `version=` risponde `400` | Versionamento nativo |
| Client HTTP a mano | `ClientConfig` | `ClientHttpRequestFactorySettings` non esiste più | `@ImportHttpServices`, `spring.http.serviceclient.*` |
| Null-safety | `package-info` + `MagazzinoClient` | warning di deprecazione su `org.springframework.lang.*` | JSpecify (`@NullMarked`) |
| `HttpStatus.UNPROCESSABLE_ENTITY` | `ErroriOrdineHttp` | warning (deprecato nel Framework 7) | Deprecazioni |
| `PostgreSQLContainer` vecchio package | `TestcontainersConfiguration` | compila ma con 2 warning (deprecato) | Testcontainers 2 |

## 4. Soluzione, in sintesi (il dettaglio è nella patch)

1. **Passo 1** – `@MockBean` → `@MockitoBean` (anche sulla 3.5).
2. **Passo 3** – `pom.xml`: `parent` 4.1.2; `starter-web` → `starter-webmvc` + `starter-restclient`; `starter-aop` → `starter-aspectj`;
   tolto `spring-retry`; Modulith `2.1.3`; Testcontainers `testcontainers-junit-jupiter` / `testcontainers-postgresql`;
   test: `starter-test` + `starter-webmvc-test` + `spring-boot-resttestclient`.
3. **Passo 4** – Jackson 3, come da tabella della traccia. Il punto delicato è `RegistroAudit`:
   ```java
   private final ObjectMapper mapper = JsonMapper.builder()
           .enable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)   // chi legge i log si aspetta ancora il numero
           .build();
   ```
4. **Passo 5** – `@EnableResilientMethods`; `@Retryable(includes = ..., maxRetries = 3, delay = 200, multiplier = 2, maxDelay = 2000, jitter = 50)`;
   `@ConcurrencyLimit(10)` al posto del `Semaphore`; su `CreaOrdineConRetry`: `@Retryable(includes = ObjectOptimisticLockingFailureException.class, maxRetries = 3, delay = 50)`.
5. **Passo 6** – `ClientConfig` ridotta a `@ImportHttpServices(group = "magazzino", types = MagazzinoClient.class)`; eliminata `MagazzinoProperties`;
   chiavi `spring.http.serviceclient.magazzino.*`; `@NullMarked` + `org.jspecify.annotations.Nullable`; `UNPROCESSABLE_CONTENT`.
   (Alternativa accettabile: tenere la configurazione a mano con `HttpClientSettings` al posto di `ClientHttpRequestFactorySettings`.)
6. **Passo 7** – import di `WebMvcTest`, `TestRestTemplate` (+ `@AutoConfigureTestRestTemplate`), Jackson nel test, `PostgreSQLContainer` nuovo;
   chiavi `spring.http.serviceclient.magazzino.*` nel `@DynamicPropertySource`.
7. **Passo 8** – `spring.persistence.exceptiontranslation.enabled`, migrator rimosso.
8. **Passo 9** – il `diff` mostra solo i `ProblemDetail`. Risposte accettabili: *accettare* (per la RFC 9457 un `type` assente
   equivale a `about:blank`, e l'ordine dei campi di un oggetto JSON non ha significato), purché si dica a chi consuma l'API;
   oppure *neutralizzare* reimpostando `about:blank`. Un `type` proprio è una terza strada: non annulla la differenza,
   è una modifica voluta del contratto. In ogni caso la decisione va scritta. Il codice è qui sotto.
9. **Fase B** – `WebConfig` con `configureApiVersioning`, `version = "1.0"/"2.0"`, test `versioneNonSupportataDa400`; `FlussoOrdineTest` con `RestTestClient`.

### Passo 9: le tre soluzioni per il `type` di `ProblemDetail`

| Scelta | Modifica al codice | Effetto sul `diff` con la baseline | Da scrivere in `MIGRAZIONE.md` |
|---|---|---|---|
| **A. Accettare** (è quella della patch) | nessuna per il `type` | `type` assente, ordine dei campi diverso | per la RFC 9457 `type` assente = `about:blank`; chi viene avvisato |
| **B. Neutralizzare** | `p.setType(URI.create("about:blank"))` | `type` ricompare; l'ordine dei campi può restare diverso | l'ordine dei campi di un oggetto JSON non ha significato |
| **C. Tipo personalizzato** | `p.setType(URI.create("https://..."))` | `type` con un valore nuovo | è un cambio del contratto: va comunicato a chi usa l'API |

**Dove si scrive:** in `src/main/java/com/shopflow/ordini/interno/ErroriOrdineHttp.java`, nei metodi `stock` (409) e
`pagamento` (422), dopo `ProblemDetail.forStatusAndDetail(...)` e prima di `return p`. Serve `import java.net.URI;`.

Soluzione C:

```java
@ExceptionHandler
ProblemDetail stock(StockInsufficienteException e) {
    var p = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    p.setType(URI.create("https://shopflow.example/problemi/stock-insufficiente"));
    p.setTitle("Stock insufficiente");
    p.setProperty("sku", e.sku());
    return p;
}

@ExceptionHandler
ProblemDetail pagamento(PagamentoRifiutatoException e) {
    var p = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    p.setType(URI.create("https://shopflow.example/problemi/pagamento-rifiutato"));
    p.setTitle("Pagamento rifiutato");
    return p;
}
```

Per la soluzione B si usa `URI.create("about:blank")` nelle stesse due righe.

L'URI di `shopflow.example` è un esempio: va scelto un identificativo stabile, diverso per ogni tipo di errore. È utile,
ma non obbligatorio, che apra una pagina di documentazione. Per verificare: riavviare l'applicazione, rilanciare
`scripts/cattura-contratto.sh dopo-4.1.2.txt` e rifare il `diff`.

La serializzazione dei tre casi è stata provata il 30/11/2026 con Spring Framework 7.0.10 e Jackson 3.1.7 su un
`ProblemDetail` isolato, non avviando ShopFlow.

## 5. Scoperte che precisano il riferimento (`02_riferimento_...`) e le slide

Misurate su ShopFlow con Boot 4.1.2. Conviene correggere il riferimento prima di usarlo in aula.

1. **`spring-boot-starter-aop` non ha un ponte.** Il riferimento (2.1) dice che `aop` → `aspectj` funziona come `web` → `webmvc`.
   Nel BOM 4.1.2 `spring-boot-starter-web` c'è ancora, `spring-boot-starter-aop` **no**: il build si ferma con "version is missing".
2. **Jackson 3 e l'ordine alfabetico.** La tabella 4.1 e la sezione 2.2 indicano l'ordine alfabetico come nuovo default che rompe i test.
   Con Jackson 3.1.7, sia il mapper di Boot sia `JsonMapper.builder().build()` **mantengono** l'ordine di dichiarazione
   (record) e di inserimento (mappe). Ciò che cambia davvero, su un mapper creato a mano, è il formato delle date.
   Questo risolve anche la voce [?] n. 5 di `02b_punti-da-verificare.md`: il mapper *di Boot* produceva già date ISO in 3.5.
3. **`ProblemDetail`.** Con Framework 7.0.10 le risposte `application/problem+json` non riportano più `"type":"about:blank"`
   e i campi escono in un altro ordine. Non è nel riferimento.
4. **`@Retryable`**: `maxAttempts = 4` equivale a `maxRetries = 3`, verificato dai test (4 chiamate). Già coerente col riferimento.
5. **`TestRestTemplate`** è "ancora ammesso", ma non è un cambio a costo zero: nuovo modulo, nuovo package, nuova annotazione.
6. **Testcontainers 2**: artefatti rinominati (non più gestiti con i vecchi nomi) e `org.testcontainers.containers.PostgreSQLContainer` deprecato.
7. **`ClientHttpRequestFactorySettings`** è sparita (c'è `HttpClientSettings`); chi non adotta `@ImportHttpServices` deve cambiarla comunque.
8. `@JsonTest` ha lasciato invariato il package; `@WebMvcTest` no.
9. **Registro eventi di Modulith su un database già popolato.** Emerso dall'errore di uno studente, non dalle prove al §2.
   Con un database che contiene eventi scritti dalla versione su Boot 3.5, l'avvio su 4.1.2 con `ddl-auto=update` registra:
   ```text
   Error executing DDL "alter table if exists event_publication_archive add column completion_attempts integer not null"
   ERROR: column "completion_attempts" of relation "event_publication_archive" contains null values
   ```
   Modulith 2.1.3 aggiunge `status`, `last_resubmission_date` e `completion_attempts`; l'ultima è un `int` primitivo
   (controllato nel jar), quindi Hibernate la crea `NOT NULL` senza default e PostgreSQL la rifiuta se la tabella ha righe.
   Lo stesso vale per `event_publication`, se non è vuota. Di norma Hibernate registra l'errore e prosegue: è prevedibile
   un fallimento successivo, quando l'applicazione usa la colonna mancante. I test con Testcontainers partono da un
   database vuoto e non lo intercettano.

   Rimedio che conserva i dati, da eseguire sul database `shopflow` con un client SQL (`psql`, pgAdmin, IDE), poi riavviare:
   ```sql
   alter table event_publication         add column if not exists completion_attempts integer not null default 0;
   alter table event_publication_archive add column if not exists completion_attempts integer not null default 0;
   ```
   Facoltativo, dopo il riavvio (quando esiste la colonna `status`):
   ```sql
   update event_publication_archive set status = 'COMPLETED' where status is null;
   ```
   In sviluppo, se i dati non servono, si può invece ricreare il database. Il rimedio SQL non è stato provato su ShopFlow.
   In aula: `ddl-auto=update` non migra i dati esistenti; in produzione serve uno script Flyway/Liquibase.

