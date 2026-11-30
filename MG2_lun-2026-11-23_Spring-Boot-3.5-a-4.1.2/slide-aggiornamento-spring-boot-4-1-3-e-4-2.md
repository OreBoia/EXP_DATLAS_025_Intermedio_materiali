# Aggiornamento Spring Boot: dalla 4.1.2 alla 4.1.3 e alla 4.2.0

Supplemento di **MG2 – Da Spring Boot 3.5 a 4.1.2** del corso **Java e Spring Boot Intermedio (EXP_DATLAS_025)**.

MG2 si è svolta lunedì 23/11 su Spring Boot 4.1.2, con un materiale scritto prima delle ultime uscite. Nei giorni precedenti erano però già usciti **Spring Boot 4.2.0** (19/11, tre giorni dopo l'inizio del corso) e **Spring Boot 4.1.3** (20/11): MG2 non li copre. Questo documento colma la differenza: dice che cosa è cambiato, che cosa fare in ShopFlow e che cosa correggere nel materiale già consegnato.

Si legge insieme a:

- `slide-da-spring-boot-3-5-a-4-1-2.md` (percorso operativo di MG2, non modificato);
- `slide-spring-boot-3-5-4-1-4-2-confronto.md` (riferimento di dettaglio: la sua sezione 3 descriveva la 4.2 *prima* del rilascio; qui si dice che cosa si è confermato, che cosa è cambiato e che cosa resta aperto, vedi sezione 4).

---

## 0. Come leggere questo file

### 0.1 Struttura

| Sezione | Contenuto |
|---|---|
| 1 | Che cosa è uscito e quando: tabella delle versioni e del supporto |
| 2 | Che cosa fare con ShopFlow: restare su 4.1.x o passare a 4.2 |
| 3 | Da 4.1.x a 4.2.0: novità e cambi, con effetto su ShopFlow |
| 4 | Esito delle voci "[GA]" del file di confronto e correzioni al materiale esistente |
| 5 | Mini-lezione di recupero (60 minuti) con tre esercizi |
| 6 | Checklist, piano di verifica, fonti |

Ogni voce della sezione 3 usa lo schema del file di confronto: *Cosa cambia · Cosa succede davvero · Trappole · Cosa si vede · Stato verifica*.

### 0.2 Etichette di affidabilità

| Etichetta | Significato |
|---|---|
| **[V]** | Confermato da una fonte ufficiale (annuncio su spring.io, pagina di release su GitHub, note di rilascio o di migrazione) consultata il 25/11/2026 |
| **[S]** | Riportato solo da una fonte secondaria (articolo, sito di monitoraggio delle versioni): da controllare sulla fonte ufficiale |
| **[?]** | Non verificato: ricavato da note precedenti al rilascio, o non trovato nelle fonti |

### 0.3 Limiti di questa preparazione

- La pagina ufficiale **"Spring Boot 4.2 Release Notes"** sul wiki di GitHub, al momento della consultazione, mostrava ancora il testo di anteprima ("Full release notes will be available when 4.2 has been released"). Le informazioni sulla 4.2.0 vengono quindi dall'annuncio su spring.io, dalla pagina di release `v4.2.0` su GitHub (elenco di novità, bug e aggiornamenti di dipendenze) e dalle note delle release candidate RC1 e RC2.
- Le note di **Spring Framework 7.1** consultate sono quelle del wiki, anch'esse ancora marcate come anteprima.
- Per la **4.1.3** l'annuncio dice solo che contiene 112 correzioni, miglioramenti alla documentazione e aggiornamenti di dipendenze; l'elenco completo non è stato ricavabile.
- Nessun esempio è stato compilato o eseguito. Gli esempi vanno provati su ShopFlow prima della lezione (vedi 6.2).

---

## 1. Che cosa è uscito e quando

### 1.1 Cronologia

| Data | Evento | Stato |
|---|---|---|
| 10/06/2026 | Spring Boot 4.1.0 | **[V]** |
| 16/11/2026 | Inizio del corso (MG1) | – |
| 19/11/2026 | **Spring Boot 4.2.0** (con Spring Framework 7.1.0, Spring Security 7.2.0, Spring Data 2026.1.0) | **[V]** per Boot e dipendenze; Framework 7.1.0 al 19/11 **[S]** |
| 20/11/2026 | **Spring Boot 4.1.3** (112 correzioni) e Spring Boot 4.0.10 | 4.1.3 **[V]**, 4.0.10 **[S]** |
| 23/11/2026 | MG2 (svolta su 4.1.2) | – |
| 30/11/2026 | MG3 | – |

### 1.2 Le tre versioni a confronto

| | **4.1.2** (MG2) | **4.1.3** | **4.2.0** |
|---|---|---|---|
| Tipo di rilascio | patch | patch: solo correzioni, nessuna novità | **minor: novità, deprecazioni, nuove dipendenze** |
| Spring Framework | 7.0.x | 7.0.x **[?]** (numero esatto non verificato) | **7.1.0** **[V]** |
| Spring Security | 7.1.x | 7.1.x **[?]** | **7.2.0** **[V]** |
| Spring Data | 2026.0 | 2026.0 **[?]** | **2026.1.0** **[V]** |
| Hibernate ORM | 7.4.x **[?]** (la 4.1.0 usava 7.4.13.Final) | 7.4.x **[?]** | **7.4.15.Final** **[V]** |
| Micrometer / Tracing | 1.17 / 1.7 | 1.17 / 1.7 **[?]** | **1.18.0 / 1.8.0** **[V]** |
| OpenTelemetry | – | – | **1.68.0** **[V]** |
| Spring Kafka | 4.1.x **[?]** | 4.1.x **[?]** | **4.2.0** **[V]** |
| Jetty | – | – | **12.1.15** **[V]** |
| Jackson | 3.0.x | 3.0.x **[?]** | **3.1** (baseline minima di Framework 7.1) **[V]** |
| Java | 17 – 25 | 17 – 25 | 17 – 26 (dalla documentazione di 4.2.0-M1; da riconfermare per il GA) **[?]** |
| Supporto open source fino al | 31/07/2027 **[S]** | 31/07/2027 **[S]** | 31/12/2027 **[S]** |
| Supporto commerciale fino al | – | – | 31/12/2028 **[S]** |

**Cosa succede davvero.** Nell'elenco degli aggiornamenti della 4.2.0 compaiono **solo** le dipendenze cambiate rispetto alla RC2. Per questo, ad esempio, Jackson e Tomcat non sono nell'elenco: nessuno dei due è cambiato tra RC2 e GA. Non si può dedurne il numero di versione finale di Tomcat (la pagina di release non lo elenca).

**Trappola.** "Si passa a 4.2 perché ha supporto più lungo": la differenza di supporto open source tra 4.1 (luglio 2027) e 4.2 (dicembre 2027) è di cinque mesi. Non è una ragione sufficiente per cambiare versione a metà corso.

---

## 2. Che cosa fare con ShopFlow

### 2.1 Raccomandazione

| Azione | Quando | Perché |
|---|---|---|
| **Passare a 4.1.3** | subito, prima di MG3 | È una patch (112 correzioni, nessuna novità): costa una riga nel `pom.xml` e non cambia l'API |
| **Restare su 4.1.x per MG3–MG9** | fino al 07/01/2027 | I laboratori sono costruiti e pensati per 4.1; cambiare versione a metà corso fa perdere tempo e rende i risultati diversi tra studenti |
| **Provare 4.2.0 su un ramo separato** | mini-lezione di recupero (sezione 5) | Serve a vedere che cosa cambia nella migrazione successiva, senza toccare il ramo principale |
| Migrare ShopFlow a 4.2 | dopo il corso | Richiede anche la scelta della versione di Spring Cloud (vedi 3.10) |

> Questa è una proposta didattica, non un obbligo: se il gruppo preferisce passare a 4.2 subito, il percorso di recupero (sezione 5) è già scritto per farlo.

### 2.2 Il passaggio a 4.1.3

**Prima (4.1.2):**

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.1.2</version>
</parent>
```

**Dopo (4.1.3):**

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.1.3</version>
</parent>
```

```bash
./mvnw -U clean verify
./mvnw dependency:tree -Dincludes=org.hibernate.orm:hibernate-core
```

**Cosa succede davvero.** Il parent di Boot fissa le versioni di tutte le dipendenze: cambiando una riga cambiano, in blocco, Spring Framework, Hibernate, Tomcat, Jackson e le altre librerie alla versione prevista dalla 4.1.3. Non servono altre modifiche nel `pom.xml` finché non si sovrascrive una versione a mano.

**Trappole.**

- Una proprietà come `<hibernate.version>…</hibernate.version>` nel `pom.xml` **vince** sul parent: una versione fissata a mano in MG2 resta quella, anche dopo l'aggiornamento. Controllare con `dependency:tree`.
- `-U` forza lo scarico dei metadati: senza, Maven può ancora usare i risultati in cache della 4.1.2.
- Una patch è "senza novità", non "senza rischi": i 112 interventi possono cambiare comportamenti marginali. Il test di fumo è la suite di ShopFlow.

**Cosa si vede.** `BUILD SUCCESS` e nessun cambio nelle API. Se un test diventa rosso solo con la 4.1.3, è un caso da segnalare: nessuna fonte consultata indica rotture tra 4.1.2 e 4.1.3.

**Stato verifica:** numero di correzioni **[V]**; contenuto delle correzioni **[?]**; nessun CVE nominato nella pagina dell'annuncio **[V]** (la pagina rimanda al supporto Enterprise per le patch di sicurezza "Day 0": per i dettagli di sicurezza controllare gli avvisi ufficiali).

---

## 3. Da Spring Boot 4.1.x a 4.2.0

### 3.1 `RestTemplate` e `TestRestTemplate` sono deprecati

**Cosa cambia.** In Boot 4.2 il supporto a `RestTemplate` e `TestRestTemplate` è **deprecato**; l'annuncio indica come sostituti `RestClient` (codice applicativo) e `RestTestClient` (test). In Framework 7.1 `RestTemplate` e i tipi collegati sono formalmente deprecati; la rimozione è prevista per Framework 8.0, **senza data**.

| Fino a 4.1.x | In 4.2 |
|---|---|
| `RestTemplate` | `RestClient` |
| `RestTemplateBuilder` | `RestClient.Builder` |
| `RestTemplateCustomizer` | `RestClientCustomizer` |
| `TestRestTemplate` | `RestTestClient` |

**Prima (funziona in 4.1.x, in 4.2 dà un avviso):**

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureTestRestTemplate
class OrdineApiTest {

    @Autowired TestRestTemplate rest;

    @Test
    void leggeUnOrdine() {
        ResponseEntity<OrdineDto> risposta = rest.getForEntity("/api/ordini/42", OrdineDto.class);
        assertThat(risposta.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
```

**Dopo (già valido in 4.1.x e in 4.2):**

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureRestTestClient
class OrdineApiTest {

    @Autowired RestTestClient client;

    @Test
    void leggeUnOrdine() {
        client.get().uri("/api/ordini/42")
              .exchange()
              .expectStatus().isOk()
              .expectBody(OrdineDto.class)
              .value(dto -> assertThat(dto.cliente()).isEqualTo("Rossi"));
    }
}
```

**Cosa succede davvero.**

- "Deprecato" non vuol dire "rimosso": il codice vecchio compila ed esegue. L'unico effetto in 4.2 è un avviso del compilatore (`[deprecation]`).
- In ShopFlow il codice di produzione di MG2 usa già `RestClient` e l'interfaccia `@HttpExchange` (`MagazzinoClient`): l'impatto è quasi tutto nei **test**, se ne esistono con `TestRestTemplate`.
- Il comando `grep -rln "RestTemplate\|TestRestTemplate" src/` mostra in pochi secondi dove intervenire.

**Trappole.**

- Con `-Werror` nel compilatore, gli avvisi diventano errori e la build si ferma: succede solo in 4.2, non in 4.1.x.
- `RestClient.exchange(...)` non lancia eccezioni sugli stati 4xx/5xx, a differenza di `retrieve()`: la gestione errori non si traduce 1:1 da `ResponseErrorHandler`.
- Il corpo della risposta va consumato (`expectBody`) nei test con rilevamento dei buffer non rilasciati.

**Cosa si vede.** `warning: [deprecation] RestTemplate in org.springframework.web.client has been deprecated`.

**Stato verifica:** deprecazione in Boot e Framework **[V]**; rimozione prevista in Framework 8.0 senza data **[V]**.

---

### 3.2 Header di inoltro (`Forwarded`, `X-Forwarded-*`): cambi tardivi

**Cosa cambia.** Dietro un proxy (nginx, ingress, load balancer) l'applicazione legge gli header di inoltro per conoscere host e protocollo originali. La 4.2 ha toccato questa parte più volte, fino al GA.

| Fatto | Fonte |
|---|---|
| Boot 4.2.0 elenca tra le novità "Refined forwarded-header support" (#52800) | pagina di release `v4.2.0` **[V]** |
| Tra le correzioni del GA: "Reactive web servers stop using forwarded headers on cloud platforms after #52800" (#52806) | pagina di release `v4.2.0` **[V]** |
| Framework 7.1: i costruttori senza argomenti di `ForwardedHeaderFilter` (MVC) e `ForwardedHeaderTransformer` (WebFlux) sono **deprecati per la rimozione**; un nuovo costruttore booleano sceglie tra `Forwarded` standard e `X-Forwarded-*`; una proprietà separata abilita `X-Forwarded-Prefix` | note Framework 7.1 **[V]** |
| RC2: con `server.forward-headers-strategy=native` (o `framework` con WebFlux) `X-Forwarded-Prefix` non imposta più il context path; per ripristinare: `server.netty.forwarded-headers.use-forwarded-prefix=true` (native) o `spring.webflux.forwarded-headers.use-forwarded-prefix=true` (framework) | note RC2 **[V]** |

**Cosa succede davvero.** Il file di confronto (sezione 3.2) riportava, dalle milestone, un nuovo default `X-Forwarded-*` e la proprietà `spring.mvc.forwarded-headers.header-format`. Dopo il rifinimento del GA (#52800) **non c'è una fonte che confermi quei nomi**: considerare quella voce provvisoria.

**Trappole.**

- Applicazione dietro proxy che manda un solo formato di header: dopo l'aggiornamento gli URL generati (redirect, header `Location` di un `201 Created`) possono avere `http://` e l'host interno.
- Applicazione esposta senza proxy fidato: abilitare l'elaborazione degli header di inoltro lascia a un client malevolo la possibilità di falsificarli.

**Cosa si vede.** `Location: http://shopflow-interno:8080/api/ordini/42` al posto dell'URL pubblico.

**Che cosa fare.** ShopFlow gira in locale senza proxy: nessuna azione. Prima di una migrazione di produzione, leggere la sezione sugli header di inoltro della *reference* di Boot 4.2 e provare un `POST` dietro il proxy reale.

**Stato verifica:** i quattro fatti **[V]**; nomi delle proprietà MVC **[?]**.

---

### 3.3 Apache Pulsar deprecato

**Cosa cambia.** Il supporto a Apache Pulsar in Boot 4.2 è deprecato (#52752). L'annuncio lo collega al passaggio del progetto Spring for Apache Pulsar alla Apache Software Foundation.

**Impatto su ShopFlow.** Nessuno: il corso usa Kafka e ActiveMQ (MG7). La voce serve solo per chiarire che "deprecato" in Boot è un avviso con tempo di preavviso, come per `RestTemplate`.

**Stato verifica:** **[V]**.

---

### 3.4 AMQP 1.0 e RabbitMQ

**Cosa cambia.** Boot 4.2 supporta il protocollo **AMQP 1.0**, in due forme: **generica** e **su misura per RabbitMQ**. Il vecchio supporto RabbitMQ (AMQP 0.9.1) resta.

**Cosa succede davvero.**

- Il cambio di nome del modulo da `spring-boot-amqp` a `spring-boot-rabbitmq` era stato annunciato per la 4.1.0-M3, poi **ritirato in M4** e rimandato alla 4.2 **[V]**.
- Le note RC2 descrivono tre differenze del client AMQP 1.0 rispetto a M1 **[V]**:
  - `spring.amqp.rabbitmq.username` e `password` non hanno più `guest` come default;
  - con `spring.amqp.rabbitmq.ssl.bundle` la porta di default diventa `5671`;
  - `spring.amqp.rabbitmq.template.exchange` e `routing-key` non hanno più la stringa vuota come default.
- La chiave dell'health indicator passa da `rabbit` a `amqprabbit`; si disattiva con `management.health.amqprabbit.enabled`.

**Trappola.** I listener `@RabbitListener` sono per AMQP 0.9.1: non si "convertono" in automatico a AMQP 1.0.

**Impatto su ShopFlow.** Nessuno (MG7 usa Kafka e ActiveMQ). I nomi esatti degli starter per 0.9.1 e 1.0 non sono stati verificati nella *reference* finale **[?]**.

**Stato verifica:** **[V]** per il supporto e le differenze RC2; **[?]** per gli starter.

---

### 3.5 Osservabilità: convenzioni OpenTelemetry (opt-in)

**Cosa cambia.** Boot 4.2 aggiunge il supporto **opt-in** alle convenzioni semantiche di OpenTelemetry per metriche e span. Secondo le note RC2 va abilitato con:

```properties
management.observations.conventions=open-telemetry
```

Prima della RC2, nessuno dei due insiemi di convenzioni era applicato.

**Cosa succede davvero.** Con le convenzioni OpenTelemetry i nomi di metriche e attributi cambiano rispetto a quelli di Micrometer. **Dashboard e allarmi costruiti sui vecchi nomi smettono di funzionare senza errori**: i grafici si svuotano.

**Effetto collegato in Framework 7.1 (anche senza questa proprietà):** gli errori 5xx tradotti da `ResponseEntityExceptionHandler`, `ResponseStatusExceptionResolver` e `DefaultHandlerExceptionResolver` sono ora registrati nell'osservazione del server HTTP. Il tag `error` di `http.server.requests` diventa il nome dell'eccezione invece di `none`, e gli span del server sono segnati come falliti. Gli errori 4xx **non** sono registrati **[V]**.

**Trappole.** Un allarme che conta le richieste con `error="none"` ora esclude le risposte 5xx gestite dagli handler di eccezioni: il conteggio cambia senza che il codice cambi.

**Cosa si vede.** Su `/actuator/metrics/http.server.requests` il tag `error` con il nome dell'eccezione (per esempio `IllegalStateException`) sulle risposte 500.

**Stato verifica:** **[V]**.

---

### 3.6 Immagini container: Ubuntu 26.04 e immagine senza shell

**Cosa cambia.** Il costruttore di immagini di default dei plugin Maven e Gradle passa da `paketobuildpacks/builder-noble-java-tiny` (Ubuntu 24.04) a `paketobuildpacks/ubuntu-resolute-builder` (**Ubuntu 26.04**). L'annuncio aggiunge le **cache di build su registry** (per condividere la cache tra i runner di CI).

| Configurazione | Immagine di esecuzione (*run image*) |
|---|---|
| nessun `builder` configurato | `paketobuildpacks/ubuntu-resolute-run-tiny:latest`, **senza shell** |
| `builder` configurato | quella indicata dal builder, `paketobuildpacks/ubuntu-resolute-run:latest`, **con shell** |

Per tornare al vecchio comportamento: `builder` = `paketobuildpacks/builder-noble-java-tiny`. La *run image* non è più "fissata" dal builder: per build riproducibili vanno impostati sia `builder` sia `runImage` a versioni precise **[V]** (note RC1).

```bash
./mvnw spring-boot:build-image
```

**Cosa succede davvero.** Senza shell, nel container non si può fare `docker exec -it … sh`, e uno `HEALTHCHECK` o un `ENTRYPOINT` scritto come `sh -c "..."` non parte. La diagnosi si fa con un'immagine di debug o con un container effimero collegato.

**Trappola.** Aggiornare a 4.2 e trovare in produzione un'immagine che si comporta diversamente solo perché la base è cambiata da Ubuntu 24.04 a 26.04.

**Stato verifica:** **[V]**. ShopFlow non costruisce immagini nel corso (Kubernetes è fuori programma), quindi è una voce di contesto.

---

### 3.7 Avvio più rapido dei jar e *properties migrator* più severo

**Cosa cambia.**

- **Avvio più rapido** dei jar eseguibili (ricerca più veloce di classi e risorse) **[V]**, con la correzione di un errore "Zip file closed" nell'accesso concorrente (#52803) **[V]**.
- `spring-boot-properties-migrator` può far **fallire l'avvio** se trova errori o avvisi: la proprietà che lo abilita non è nominata nelle note RC1, che rimandano alla documentazione di upgrade **[?]**.
- Correzione importante per MG2: **"Properties migrator misses some properties renamed in 4.0"** (#52809) è risolta in 4.2.0 **[V]**.

**Cosa succede davvero.** In MG2 si è usato il *properties migrator* per trovare le proprietà rinominate dalla 4.0. Quella versione dello strumento **non vedeva alcune delle proprietà rinominate**: un avvio "pulito" non garantiva che non ce ne fossero.

**Che cosa fare.** Nella mini-lezione (sezione 5) si ripete il controllo con il migrator della 4.2.0 su un ramo di prova e si confronta l'elenco con quello ottenuto in MG2. Non è noto se la correzione sia stata portata anche nelle patch 4.1.x **[?]**.

**Stato verifica:** **[V]** per le tre voci; nome della proprietà "fail" **[?]**.

---

### 3.8 Cambiamenti di comportamento senza modifiche al codice (note RC2)

Le note RC2 contengono una sezione "Upgrading from Spring Boot 4.1" con tre casi in cui il comportamento cambia **senza toccare il codice**. Il GA è la versione che li include.

| Cambio | Effetto | Rimedio |
|---|---|---|
| **Redis**: `spring.data.redis.database` (o la parte database di `spring.data.redis.url`) ora si applica anche con `spring.data.redis.masterreplica.nodes` | prima era ignorata: i dati stavano nel database 0 | rimuovere la proprietà o impostarla a `0` |
| **WebFlux**: `X-Forwarded-Prefix` non imposta più il context path (vedi 3.2) | gli URL generati perdono il prefisso del proxy | `…forwarded-headers.use-forwarded-prefix=true` |
| **SSL bundle** con `options.ciphers` o `options.enabled-protocols` usato da client/server gRPC, client LDAP, LDAP embedded, esportatori OTLP | **l'avvio fallisce** (prima l'opzione era ignorata) | togliere le opzioni o usare un bundle separato |

Inoltre: il client LDAP non supporta più il ricaricamento dei bundle SSL **[V]**.

**Perché conta per gli studenti.** Il terzo caso è l'opposto di una proprietà ignorata in silenzio: Boot diventa **più severo** e rifiuta di avviarsi. È una tendenza da ricordare: ogni minor può trasformare in errore ciò che prima era un avviso muto. ShopFlow usa Spring MVC e non ha Redis master/replica né gRPC o LDAP: i tre punti sono **esempi del tipo di rottura**, non lavoro da fare.

**Stato verifica:** **[V]** (note RC2; nessuna verifica sul testo finale del GA **[?]**).

---

### 3.9 Spring Framework 7.1: cosa tocca ShopFlow

Le note di Framework 7.1 elencano molti cambi. Questa tabella tiene solo quelli con un effetto concreto sul codice e sui test del corso.

| Cambio | Che cosa succede | Dove tocca ShopFlow |
|---|---|---|
| **Baseline Jackson 3.1** | versione minima 3.1 | già coperto dalla BOM di Boot |
| **Baseline Hibernate ORM 7.3** | versione minima 7.3; la compatibilità runtime con 7.1 e 7.2 è mantenuta "per ora" | risolve il dubbio sulle versioni: Boot 4.2.0 usa **7.4.15.Final** |
| **`ProblemDetail.instance` non automatico** | il campo `instance` non è più riempito con il percorso della richiesta (#35969); va impostato a mano o con `ErrorResponse.Interceptor` | MG8 e gli handler REST: un test che legge `instance` trova `null` |
| **`ProblemDetail` in MVC, opt-in** | `WebMvcConfigurer#configureProblemDetails` con `ProblemDetailsConfigurer.renderUnhandledExceptions(true)`; le eccezioni non gestite danno un 500 generico senza il messaggio; testo personalizzabile con `MessageSource` | gestione errori REST |
| **Timeout `0` = nessun timeout** | per connessione, lettura e blocco (`ReactorClientHttpRequestFactory`, `JettyClientHttpRequestFactory`, `WebTestClient` ecc.); valori negativi e `Duration` sotto il millisecondo (che si troncherebbero a 0) sono **rifiutati** | `MagazzinoClient` (`read-timeout`): controllare i valori in configurazione |
| **`RestClient.Builder` parte dai convertitori di default** | sovrascrivere un convertitore mantiene gli altri; `disableDefaults()` per un insieme minimo | client HTTP personalizzati |
| **JAXB non rilevato sui server** | un endpoint XML con JAXB va registrato a mano (`Jaxb2RootElementHttpMessageConverter` in `configureMessageConverters`) | solo se ci sono endpoint XML |
| **Contesto di test: configurazione di default rilevata anche nelle superclassi e nelle classi che racchiudono** (#31456) | classi `@Configuration` annidate o file XML di default possono aggiungere bean inattesi o far fallire test; un avviso viene registrato dalla 7.0.6 | **test di ShopFlow con `@Configuration` annidate o con gerarchie di test**: cercare l'avviso nei log |
| **`HandlerMappingIntrospector` rimosso** (#36481) | era usato soprattutto da Spring Security e implementava `CorsConfigurationSource`: l'applicazione può perdere un bean `CorsConfigurationSource`; esiste `DefaultPreFlightRequestHandler` per le richieste *preflight* | **MG8** (CORS e sicurezza) |
| **`MultipartHttpMessageConverter`** | `FormHttpMessageConverter` gestisce solo form URL-encoded; il nuovo converter legge e scrive i multipart; `RestClient` legge risposte multipart; `RestTestClient` le testa | upload di file, se presenti |
| **Metodo HTTP `QUERY`** (RFC 10008) | si usa `RequestMethod.QUERY` su `@RequestMapping`, con corpo form o JSON; non esiste ancora `@QueryMapping` né un DSL dedicato | citazione: ricerche con corpo |
| **JsonUnit nei test** | spring-test supporta JsonUnit accanto a JSONassert (non più mantenuto): `net.javacrumbs.json-unit:json-unit-core` nel classpath di test; **JsonUnit ha la precedenza se entrambi sono presenti, e cambia i messaggi di errore** | test che confrontano JSON (vedi il test di regressione del file di confronto, sezione 5.2) |
| **WebFlux: limiti multipart** | `maxDiskUsagePerPart` 1 MB e `maxParts` 50 per default | non usato (ShopFlow è MVC) |
| **`WebClient` con proxy di sistema** | `proxyWithSystemProperties()` applicato per default | non usato nel corso |
| **Deprecazioni** | `RestTemplate` e tipi collegati; costruttori senza argomenti di `ForwardedHeaderFilter` e `ForwardedHeaderTransformer`; `AllEncompassingFormHttpMessageConverter` (→ `MultipartHttpMessageConverter`); `DataBinder#disallowedFields` (→ constructor binding o `allowedFields`); supporto Apache Derby; `PropertyAccessorUtils` (→ `PropertyPath`) | vedi 3.1 e 3.2 |
| **JPA 4.0 / Hibernate 8.0** | primi supporti (`@PersistenceAgent`, descrittori di modulo in `PersistenceUnitInfo`, allineamento di `SpringBeanContainer`); le nuove funzioni JPA 4.0 richiedono Hibernate 7.1 | futuro, nessun impatto ora |

**Esempio – `ProblemDetail` con `instance` impostato a mano (MVC):**

```java
@RestControllerAdvice
class ErroriRest {

    @ExceptionHandler(OrdineNonTrovato.class)
    ProblemDetail nonTrovato(OrdineNonTrovato e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        p.setInstance(URI.create("/api/ordini/" + e.getId()));   // da 7.1 non è più automatico
        return p;
    }
}
```

**Cosa si vede.** Un test che prima passava perché `instance` era valorizzato dal framework e ora trova il campo assente o nullo.

**Stato verifica:** tutta la tabella **[V]** sulle note di Framework 7.1 (pagina ancora marcata anteprima). La firma esatta di `configureProblemDetails` e il package di `ProblemDetailsConfigurer` vanno controllati nella *reference* **[?]**.

---

### 3.10 Spring Cloud: attenzione alla versione (MG6, Eureka)

**Cosa cambia.** Ogni versione di Boot ha la propria linea di Spring Cloud.

| Boot | Spring Cloud |
|---|---|
| 4.1.x | **2025.1.x** ("Oakwood"): la 2025.1.2 dichiara compatibilità con Boot 4.1.0 **[V]** |
| 4.2.x | **2026.0.0** ("Paddington"): la RC1 è basata su Boot 4.2.0-RC1 **[V]**; il rilascio GA è dato come previsto per il 19/11 solo da fonti secondarie **[S]** |

Novità annunciata per la 2026.0: Spring Cloud Bus non è più un progetto a sé e confluisce in Spring Cloud Stream **[V]** (note delle RC).

**Perché conta.** In MG6 ShopFlow registra i servizi su Eureka: passando a Boot 4.2 va cambiata **anche** la versione del BOM di Spring Cloud, altrimenti le due non sono compatibili. È uno dei motivi per cui la raccomandazione è restare su 4.1.x per i laboratori.

**Trappola.** Aggiornare solo il parent di Boot e lasciare `spring-cloud-dependencies` 2025.1.x: l'avvio può fallire con errori di classe non trovata o metodo mancante.

**Stato verifica:** matrice di compatibilità aggiornata **[?]** (controllare la pagina "Version Mappings" di spring.io prima di decidere).

---

### 3.11 Spring Security 7.2 e Spring Data 2026.1

Boot 4.2.0 porta Spring Security **7.2.0** e Spring Data **2026.1.0** **[V]**. Il dettaglio delle novità di queste due librerie **non è stato verificato** in questa preparazione: la pagina "What's New" di Security 7.2 consultata era ancora la versione di sviluppo. Per MG5 (transazioni e dati) e MG8 (sicurezza) non risultano rotture note; prima di tenere la lezione leggere la sezione "What's New" e le note di migrazione di ciascuna **[?]**.

---

## 4. Esito delle voci "[GA]" e correzioni al materiale esistente

Il file di confronto (`slide-spring-boot-3-5-4-1-4-2-confronto.md`) marcava con **[GA]** tutto ciò che riguardava 4.2 e Framework 7.1 e andava ricontrollato dopo il rilascio. Questa sezione chiude quel debito, voce per voce.

### 4.1 Stato delle voci del file di confronto

| Voce (sezione del confronto) | Esito | Dove è trattata qui |
|---|---|---|
| Boot 4.2 rilasciato il 19/11/2026 (1.1) | **Confermato** [V] | 1.1 |
| Framework 7.1 con Boot 4.2 (1.2) | **Confermato**: 7.1.0 [V] sulle dipendenze di Boot; data di uscita del Framework [S] | 1.1 |
| Security 7.2 (1.2) | **Confermato**: 7.2.0 [V]; novità non verificate [?] | 3.11 |
| Jackson 3.1 (1.2) | **Confermato** come baseline del Framework [V]; versione esatta nel BOM di 4.2.0 non verificata [?] | 3.9 |
| Hibernate "7.4.14.Final (RC2)" (1.2) | **Corretto**: Boot 4.2.0 usa **7.4.15.Final** [V] | 4.2 |
| Micrometer 1.18 / Tracing 1.8 (1.2) | **Confermato**: 1.18.0 e 1.8.0 [V] | 1.2 |
| "Kafka client 4.2" (1.2) | **Corretto**: la dipendenza è **Spring for Apache Kafka 4.2.0** [V], non il client Apache Kafka | 4.2 |
| Supporto 4.2 fino al 31/12/2027 (commerciale 31/12/2028) (1.2) | Riportato solo da fonti secondarie [S] | 1.2 |
| `RestTemplate` / `TestRestTemplate` deprecati (3.1) | **Confermato** [V] | 3.1 |
| Header `Forwarded`, default `X-Forwarded-*` e `header-format` (3.2) | **Provvisorio**: rifinito in #52800; nomi delle proprietà non confermati [?] | 3.2 |
| `Set` e `Map` mantengono l'ordine (3.3) | **Non verificato** nel GA [?] | 4.3 |
| Tomcat: `server.tomcat.servlet.*` (3.4) | **Non verificato** nel GA [?] | 4.3 |
| AMQP 1.0 e due starter per RabbitMQ (3.5) | **Confermato** il supporto AMQP 1.0 [V]; nomi degli starter [?] | 3.4 |
| Osservabilità: convenzioni OpenTelemetry (3.6) | **Confermato** (opt-in, chiave `management.observations.conventions`) [V]; OTel **1.68.0**, non 1.64.0 | 3.5 |
| Kafka: `KafkaAdmin` dedicato e arresto ordinato (3.7) | **Non verificato** nel GA [?] | 4.3 |
| Framework 7.1: altre differenze (3.8) | **Confermato** nelle note del Framework (ancora marcate anteprima) [V] | 3.9 |
| Buildpacks, Ubuntu 26.04, modalità `tools` (3.9) | **Confermato** per builder e run image [V]; SBOM nella modalità `tools` [?] | 3.6, 4.3 |
| Cambi RC2 che possono fermare l'avvio (3.10) | **Confermato** sulle note RC2 [V]; testo finale del GA non riletto [?] | 3.8 |
| `RetryPolicySettings` con timeout (confronto 4.1, riga "Resilienza") | **Non verificato** [?] | 4.3 |
| **Mancava**: Apache Pulsar deprecato | Aggiunto [V] | 3.3 |
| **Mancava**: correzione del *properties migrator* (#52809) | Aggiunto [V] | 3.7 |
| **Mancava**: 5xx nel tag `error` di `http.server.requests` | Aggiunto [V] | 3.5 |
| **Mancava**: Spring Cloud 2025.1 vs 2026.0 | Aggiunto [V]/[S] | 3.10 |

### 4.2 Correzioni da applicare al materiale esistente

| # | Dove | Che cosa dice | Che cosa va detto | Gravità |
|---|---|---|---|---|
| C1 | MG2: "Spring Boot 4.2 e Framework 7.1 sono attesi a novembre 2026" | futuro | **Sono usciti il 19/11/2026**; il corso passa a 4.1.3 (sezione 2) | Bassa: solo la data |
| C2 | MG2: "Boot 4.1 … Hibernate 7.1" | 7.1 | Boot 4.1 usa una versione 7.x più recente; per la 4.2.0 è **7.4.15.Final**. Controllare quella reale con `dependency:tree` (vedi 2.2) | **Media**: lo studente può cercare note di una versione sbagliata |
| C3 | MG2: "`RestTemplate` sarà deprecato in Framework 7.1" | futuro | **È deprecato** in Framework 7.1 e in Boot 4.2 (3.1) | Bassa |
| C4 | Confronto 1.2: "Kafka client 4.2" | client Apache Kafka | In 4.2.0 la voce è **Spring for Apache Kafka 4.2.0**; la versione del client Kafka non è stata verificata [?] | Media |
| C5 | Confronto 1.2: OTel "1.64.0" | 1.64 | **1.68.0** nel set di dipendenze di Boot 4.2.0 [V] | Bassa |
| C6 | Confronto 3.2: nome della proprietà `…header-format` | preso dalle milestone | Considerare provvisorio (3.2) | Media: lo studente potrebbe scrivere una proprietà che non esiste |
| C7 | Confronto: nessun cenno a Pulsar | – | Aggiungere la deprecazione (3.3) | Bassa |
| C8 | MG2: uso del *properties migrator* come prova di migrazione completa | un avvio pulito = nessuna proprietà rinominata | Il migrator di 4.1 **perdeva alcune proprietà rinominate in 4.0** (#52809): ripetere il controllo con quello di 4.2 (3.7) | **Media** |
| C9 | MG2: "versione non supportata → `400`" (API versioning) | stato 400 | Resta **non verificato** [?]: provare con un test reale su ShopFlow, non insegnarlo come fatto | Media |

> **Nota.** Gli ID del tipo `C1…C9` non sono nel materiale originale: servono solo a citare le correzioni nella lezione. Il file MG2 e il file di confronto **non sono stati modificati**: le correzioni vanno applicate (se si decide di farlo) con `aggiungi-a-slide`, chiedendo conferma voce per voce.

### 4.3 Voci del confronto ancora non verificate dopo il GA

Queste voci erano nel file di confronto, **non** sono state trovate né confermate né smentite nelle fonti consultate. Restano **[?]**: non insegnarle come fatti finché non sono controllate sulla *reference* di Boot 4.2.

- `Set` e `Map` mantengono l'ordine di dichiarazione nella configurazione (confronto 3.3).
- Proprietà `server.tomcat.servlet.*` (confronto 3.4).
- `KafkaAdmin` dedicato e arresto ordinato dei listener Kafka (confronto 3.7).
- SBOM nel jar `tools` e `RetryPolicySettings` con timeout (confronto 3.9 e 4.1).
- Nomi esatti degli starter AMQP (3.4 qui).
- Nome della proprietà che fa fallire l'avvio al *properties migrator* (3.7 qui).

---

## 5. Mini-lezione di recupero (60 minuti)

**Quando.** All'inizio di MG3 (30/11/2026), prima dei contenuti previsti. In alternativa: come compito guidato a distanza per chi era in aula il 23/11.
**Prerequisiti.** ShopFlow dell'MG2 funzionante su 4.1.2, con i test verdi.
**Obiettivo.** Gli studenti sanno (1) che cosa è cambiato tra 4.1.2, 4.1.3 e 4.2.0, (2) portano ShopFlow a 4.1.3, (3) hanno visto con i propri occhi che cosa si rompe o si segnala in 4.2.

### 5.1 Scaletta

| Minuti | Attività | Materiale |
|---|---|---|
| 0–10 | **Notizie.** Che cosa è uscito (1.1), perché si resta su 4.1.x per i laboratori (2.1), che cosa significa "patch" e "minor" | tabelle 1.1, 1.2, 2.1 |
| 10–25 | **Dimostrazione dal vivo: `RestTemplate` deprecato.** Il docente porta un test di prova su 4.2, mostra l'avviso e il passaggio a `RestTestClient` | 3.1 |
| 25–40 | **Laboratorio 1**: passaggio a 4.1.3 e verifica della versione di Hibernate | esercizio Facile |
| 40–55 | **Laboratorio 2 (opzionale)**: ramo `prova-boot-4.2` con *properties migrator* e controllo delle metriche | esercizi Medio e Difficile |
| 55–60 | **Chiusura**: che cosa resta aperto (4.3), che cosa ricontrollare prima di una migrazione vera (6.1) | 4.3, 6.1 |

### 5.2 Preparazione del docente

1. Creare il ramo `prova-boot-4.2` da ShopFlow e provare **prima** la procedura: non sono stati compilati né eseguiti gli esempi di questo documento.
2. Controllare che Maven risolva `4.2.0` dal repository centrale nella rete dell'aula (`./mvnw -U dependency:resolve`).
3. Se il tempo manca, tenere solo il dimostrativo (10–25) e il laboratorio 1: il laboratorio 2 si assegna per casa.

### 5.3 Esercizio Facile — Passare a 4.1.3

**Consegna.** Nel ramo principale di ShopFlow porta il parent di Boot da 4.1.2 a 4.1.3, esegui la build completa e scrivi quale versione di `hibernate-core` stai usando.

**Soluzione.**

```bash
# 1. in pom.xml: <version>4.1.2</version> → <version>4.1.3</version> (solo il parent)
./mvnw -U clean verify
./mvnw dependency:tree -Dincludes=org.hibernate.orm:hibernate-core
```

L'ultima riga stampa `org.hibernate.orm:hibernate-core:jar:<versione>:compile`: quella è la risposta.

**Criteri di controllo.** `BUILD SUCCESS`; la versione di Hibernate letta dal comando, **non** dal materiale di MG2 (vedi C2); nessuna `<hibernate.version>` fissata a mano nel `pom.xml`.

### 5.4 Esercizio Medio — Cercare e migrare `TestRestTemplate`

**Consegna.** Trova nel progetto tutti gli usi di `RestTemplate` e `TestRestTemplate`. Scegli **un** test che usa `TestRestTemplate` e riscrivilo con `RestTestClient`, in modo che resti verde.

**Soluzione (traccia).**

```bash
grep -rln "RestTemplate\|TestRestTemplate" src/
```

Poi nel test: sostituire `@AutoConfigureTestRestTemplate` con `@AutoConfigureRestTestClient`, iniettare `RestTestClient` al posto di `TestRestTemplate` e riscrivere le asserzioni con `exchange()`, `expectStatus()` e `expectBody()` come nell'esempio "Dopo" di 3.1.

**Domande di verifica.**

- Che cosa succede alla build di ShopFlow su 4.1.3 se lasci `TestRestTemplate`? *Nulla: funziona, senza avvisi.*
- E su 4.2.0? *Funziona, con un avviso `[deprecation]`; con `-Werror` la build si ferma.*
- Perché `MagazzinoClient` (con `RestClient` e `@HttpExchange`) non è toccato? *Perché usa già il client raccomandato.*

> Se in ShopFlow non esiste alcun test con `TestRestTemplate`, l'esercizio diventa: **scrivere** un test di `GET /api/ordini/{id}` con `RestTestClient`.

### 5.5 Esercizio Difficile — Un ramo di prova su 4.2.0

**Consegna.** Crea il ramo `prova-boot-4.2` e porta il parent a `4.2.0`. Poi:

1. aggiungi `spring-boot-properties-migrator` e avvia l'applicazione: confronta l'elenco con quello ottenuto in MG2 (C8);
2. apri `/actuator/metrics/http.server.requests` e annota i nomi dei tag; prova poi `management.observations.conventions=open-telemetry` e confronta;
3. scrivi un test che provoca un errore 5xx gestito da un `@ExceptionHandler` e controlla il tag `error`;
4. scrivi un test che verifica il campo `instance` di un `ProblemDetail` di errore 404 e rendilo verde impostando `instance` a mano (esempio in 3.9).

**Soluzione (traccia).**

```xml
<!-- solo nel ramo di prova -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-properties-migrator</artifactId>
    <scope>runtime</scope>
</dependency>
```

```properties
# application.properties, solo nel ramo di prova
management.observations.conventions=open-telemetry
```

```java
@Test
void notFoundHaIstanza() {
    client.get().uri("/api/ordini/999")
          .exchange()
          .expectStatus().isNotFound()
          .expectBody()
          .jsonPath("$.instance").isEqualTo("/api/ordini/999");
}
```

**Che cosa ci si aspetta.**

- Al passo 1 un elenco di proprietà obsolete, eventualmente più lungo di quello di MG2 se la correzione #52809 funziona come descritto.
- Al passo 2 nomi di metriche e di attributi diversi con le convenzioni OpenTelemetry.
- Al passo 4 un test rosso **prima** del `setInstance(...)` e verde dopo.

**Domande di verifica.**

- Perché il ramo di prova non deve diventare il ramo di consegna dei laboratori? *Perché Spring Cloud (MG6) e i laboratori sono legati a 4.1; vedi 3.10.*
- Che cosa dimostra il passo 3? *Che il tag `error` ora riflette le eccezioni dei 5xx gestiti, e che un allarme basato su `error="none"` cambia valore senza modifiche al codice.*

> **Avvertenza.** Il passo 4 dipende dal comportamento descritto nelle note di Framework 7.1 (3.9). Se il test risulta già verde senza `setInstance`, la regola vale solo per una configurazione particolare: annotarlo e riportarlo, non forzarlo.

---

## 6. Checklist, piano di verifica, fonti

### 6.1 Checklist di migrazione (4.1.x → 4.2.0)

Da usare per ShopFlow dopo il corso e per i progetti dei corsisti.

1. **Branch separato** e test verdi prima di cominciare.
2. **Parent** a `4.2.0` e, se si usa Spring Cloud, BOM compatibile (3.10).
3. **`./mvnw -U clean verify`**; controllare gli avvisi `[deprecation]`.
4. **`grep` per `RestTemplate` e `TestRestTemplate`** (3.1).
5. **Properties migrator** della 4.2: leggere l'elenco, correggere, poi rimuoverlo (3.7).
6. **Proprietà che cambiano comportamento** (3.8): Redis master/replica, prefisso di inoltro, opzioni degli SSL bundle.
7. **Header di inoltro**: provare un `POST` dietro il proxy reale (3.2).
8. **Dashboard e allarmi**: confrontare i nomi delle metriche e il tag `error` (3.5).
9. **Test**: classi `@Configuration` annidate e `ProblemDetail.instance` (3.9).
10. **Immagini container**: controllare `HEALTHCHECK` e `ENTRYPOINT` senza shell (3.6).
11. **Timeout**: nessun valore `0` o negativo non voluto (3.9).
12. **Ricontrollare** la sezione 4.3 sulla *reference* finale.

### 6.2 Piano di verifica prima della lezione

Questo documento **non è stato eseguito**. Prima di usarlo in aula:

| # | Controllo | Come | Esito atteso |
|---|---|---|---|
| V1 | Parent 4.1.3 risolve | `./mvnw -U dependency:resolve` | nessun errore |
| V2 | Versione di Hibernate in 4.1.3 | `dependency:tree` (2.2) | un numero **7.x**, da annotare |
| V3 | Gli esempi di 3.1 compilano | ramo di prova su 4.2.0 | `@AutoConfigureRestTestClient` e `RestTestClient` risolti |
| V4 | Avviso `[deprecation]` visibile | `maven.compiler.showDeprecation=true` | avviso su un `TestRestTemplate` |
| V5 | Migrator di 4.2 | avvio con la dipendenza (5.5) | elenco di proprietà obsolete |
| V6 | Proprietà OTel | avvio con `management.observations.conventions=open-telemetry` | nessun errore all'avvio |
| V7 | `ProblemDetail.instance` | test di 5.5 | rosso prima, verde dopo `setInstance` |
| V8 | Firma di `configureProblemDetails` | *reference* del Framework 7.1 | allineare l'esempio di 3.9 |
| V9 | Matrice Spring Cloud | pagina di compatibilità di Spring Cloud | confermare 3.10 |
| V10 | Voci di 4.3 | *reference* di Boot 4.2 | promuovere a [V] o togliere |

### 6.3 Fonti consultate (25/11/2026)

- Annuncio di Spring Boot 4.2.0 e pagina di release `v4.2.0` su GitHub: <https://github.com/spring-projects/spring-boot/releases/tag/v4.2.0>
- Note di rilascio di Spring Boot 4.2 (wiki, ancora in anteprima al momento della consultazione) e note delle RC1 e RC2: <https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes>
- Annuncio di Spring Boot 4.1.3 e 4.0.10 (20/11/2026): <https://spring.io/blog>
- Novità di Spring Framework 7.1 (wiki, ancora in anteprima): <https://github.com/spring-projects/spring-framework/wiki>
- Pagina del progetto Spring Boot (supporto): <https://spring.io/projects/spring-boot>
- Pagina del progetto Spring Cloud (versioni): <https://spring.io/projects/spring-cloud>

**Non raggiunte:** la pagina GitHub del tag `v4.1.3` (elenco delle 112 correzioni) e la *reference* "What's New" del Framework 7.1. Le date di supporto di 4.1 e 4.2 vengono da fonti secondarie [S].

---

*Fine del documento. Versione 1.0 del 25/11/2026.*
