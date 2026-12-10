# Microservizi: quando e come

## Spiegazione teorica

**Dal monolite modulare ai microservizi**
- **Monolite modulare** (MG3): un solo programma da distribuire, diviso in moduli con confini verificati; le chiamate tra moduli sono chiamate di metodo
- **Microservizi**: più programmi indipendenti, ciascuno con il suo ciclo di rilascio e i suoi dati; le chiamate tra servizi passano dalla rete
- Il passaggio cambia tre cose: la chiamata può fallire o rallentare, la transazione locale non copre più due servizi, il deploy diventa più d'uno da gestire

**Vantaggi e costi**
- Vantaggi: rilascio indipendente, scalabilità per singolo servizio, team autonomi, un guasto resta confinato (se il sistema è ben progettato)
- Costi: la rete è inaffidabile (lenta, interrotta, duplicata), i dati sono distribuiti e la consistenza è più difficile (MG9), serve osservabilità per capire cosa succede tra i servizi, i test e le operazioni costano di più, i contratti tra servizi vanno versionati
- Un'architettura a microservizi fatta male è un **monolite distribuito**: tutti i difetti del monolite più quelli della rete

**Quando sì e quando no**
- Punto di partenza: il **monolite modulare**; si estrae un servizio quando c'è un motivo concreto
- Motivi validi: un modulo ha carichi molto diversi dagli altri, un ritmo di rilascio diverso, un team proprio, requisiti di isolamento o di tecnologia diversi
- Motivi deboli: "è la moda", "così è più pulito" (la pulizia si ottiene già con i moduli), team piccolo e dominio ancora incerto
- Si procede per gradi: si estrae un modulo alla volta e il resto del sistema continua a funzionare (*Strangler Fig*)

**Scomporre per bounded context**

Un bounded context è una **stanza del sistema in cui una parola ha un solo significato**. Nella stessa azienda "articolo" vuol dire cose diverse per chi vende e per chi gestisce il magazzino: per il primo è una riga con un prezzo, per il secondo è un numero di pezzi sullo scaffale. Il confine si traccia dove il significato cambia: è lì che un servizio può nascere senza confondere nessuno.

- Un **bounded context** (DDD) è un'area del dominio in cui i termini hanno un significato preciso: "articolo" per gli `ordini` è una riga con un prezzo, per il `magazzino` è una giacenza da gestire
- I confini migliori sono quelli già trovati con i moduli di MG3: se i confini del monolite sono sbagliati, i servizi li renderanno più costosi da correggere
- Regola pratica: ciò che cambia insieme sta insieme; ciò che può cambiare separatamente può diventare un servizio

Esempio: la stessa parola "articolo" in due contesti di ShopFlow. Ognuno ha la sua classe; in comune hanno solo lo `sku`, l'identificatore.
```java
// ordini (order-service): un "articolo" è una riga dell'ordine, con quantità e prezzo
public record RigaOrdine(String sku, int quantita, Denaro prezzo) {
    public Denaro importo() { return prezzo.per(quantita); }
}
```
```java
// magazzino (inventory-service): un "articolo" è una giacenza, non sa nulla di prezzi
class ArticoloEntity {
    private String sku;
    private int giacenza;

    void scarica(int quantita) {
        if (giacenza < quantita) throw new StockInsufficienteException(sku);
        giacenza -= quantita;
    }
}
```
- `ordini` non importa `ArticoloEntity`, e `magazzino` non importa `RigaOrdine`: il collegamento è solo lo `sku` nella chiamata di scarico
- Questo è il motivo per cui il confine MG3 (`verify()`) diventa un confine di rete in MG6

**Database per servizio**
- Ogni servizio possiede i suoi dati: nessuna tabella condivisa, nessun `join` tra database di servizi diversi
- I dati di un altro servizio si ottengono dalla sua API o da eventi (MG7), mai leggendo il suo database
- Conseguenza: una operazione che tocca due servizi non può più stare in una sola transazione (MG5): si usano saga e compensazioni (MG9)

**Configurare un servizio per l'ambiente distribuito**
- Ogni servizio ha un nome (`spring.application.name`) e una configurazione **esterna**: indirizzi, credenziali e porte arrivano da variabili d'ambiente o da profili, non dal codice
- Gli indirizzi degli altri servizi non si scrivono a mano nel codice
- Con Actuator si espongono health, liveness e readiness: la piattaforma (per esempio Kubernetes) li usa per decidere se mandare traffico a un'istanza

**Comunicazione sincrona e client dichiarativo**
- Chiamata sincrona: il chiamante aspetta la risposta (HTTP/REST); semplice, ma accoppia i due servizi nel tempo
- Il client dichiarativo `@HttpExchange` (MG2) descrive la chiamata con un'interfaccia; nell'architettura esagonale è un **adattatore in uscita** che implementa una porta
- Passare da modulo a servizio significa cambiare l'adattatore: la porta e il dominio restano uguali
- Servono sempre **timeout** sulla connessione e sulla lettura: senza, un servizio lento blocca il chiamante

**Service discovery con Eureka**

Eureka è una **rubrica condivisa dei servizi**. Ogni servizio, quando parte, lascia il proprio nome, indirizzo e porta; poi ripete periodicamente "sono ancora qui", come un segnale di vita. Chi deve chiamare un servizio non conosce più il suo indirizzo fisso: chiede alla rubrica il nome e riceve gli indirizzi attivi. Un servizio che smette di farsi sentire per troppo tempo viene tolto dalla rubrica.

- Un registro (**Eureka**) conosce le istanze dei servizi: ogni servizio si registra all'avvio e segnala di essere vivo con un heartbeat
- Il chiamante usa il **nome logico** (`inventory-service`) e Spring Cloud LoadBalancer sceglie un'istanza tra quelle registrate
- In Kubernetes la discovery la fa già la piattaforma con i suoi Service e il DNS: Eureka qui serve a capire il meccanismo; in alternativa si usano URL fissi
- Spring Cloud ha un proprio calendario di rilascio: ogni versione è compatibile con alcune versioni di Spring Boot

Esempio minimo: il servizio si registra con il suo nome, il chiamante usa quel nome.
```properties
# inventory-service: si registra su Eureka con il nome logico
spring.application.name=inventory-service
eureka.client.service-url.defaultZone=http://localhost:8761/eureka
```
```bash
# Con il registro acceso: le istanze registrate sotto quel nome (qui una sola)
curl -H "Accept: application/json" http://localhost:8761/eureka/apps/INVENTORY-SERVICE
```
```java
// order-service: il chiamante usa il NOME, non un indirizzo (il builder @LoadBalanced è nell'esempio Intermedio)
builder.baseUrl("http://inventory-service").build();
```
Se si avvia una seconda istanza di `inventory-service` sulla porta 8083, il chiamante non cambia: Spring Cloud LoadBalancer distribuisce le chiamate tra le istanze registrate.

**Osservabilità minima**
- Quando una richiesta attraversa più servizi, i suoi log finiscono in processi diversi: senza un filo comune non si capisce quali righe appartengono alla stessa richiesta
- **Log strutturati**: ogni riga è un JSON con campi fissi (timestamp, livello, nome del servizio, messaggio), così una macchina può filtrarla
- **Trace ID**: un identificatore creato alla prima richiesta e scritto in ogni riga di log di tutti i servizi coinvolti. Righe con lo stesso valore appartengono alla stessa richiesta
- **Span ID**: identifica un singolo passaggio della richiesta, per esempio una chiamata da un servizio all'altro
- Micrometer Tracing aggiunge `traceId` e `spanId` al log e li inoltra negli header delle chiamate HTTP. L'inoltro funziona solo con un client costruito dal builder di Spring Boot (vedi l'esempio Intermedio)

## Esempi teorici di utilizzo

- **Un catalogo con picchi di traffico**: la consultazione del catalogo riceve cento volte le richieste degli ordini; separarla permette di scalarla da sola senza duplicare tutto il resto
- **Due team che rilasciano a ritmi diversi**: il team del magazzino pubblica ogni giorno, quello dei pagamenti ogni mese; servizi separati permettono di non bloccarsi a vicenda
- **Quando non spezzare**: una squadra di cinque persone con un dominio ancora in evoluzione ottiene più vantaggi da un monolite modulare che da cinque servizi da far funzionare insieme
- **Il database condiviso come errore**: due servizi che leggono le stesse tabelle non possono cambiare lo schema in autonomia, quindi sono un monolite distribuito
- **Un servizio lento**: se il magazzino risponde in 20 secondi e non c'è un timeout, gli ordini si accumulano e a loro volta diventano lenti
- **Un guasto momentaneo**: il servizio è riavviato per 2 secondi; una lettura ripetuta con attese crescenti riesce al secondo tentativo, senza far fallire l'utente
- **Troppe richieste a un servizio fragile**: cento ordini contemporanei fanno cadere il servizio con una query pesante; un limite di dieci chiamate in corso lo protegge
- **Trovare un errore tra servizi**: un ordine fallisce e non si capisce in quale dei tre servizi; il trace ID mostra l'intero percorso

## Esempi di codice

### Base
Cosa mostra: `order-service` chiama `inventory-service` con un client `@HttpExchange` che implementa la stessa porta usata prima dal modulo `magazzino`.

```java
// order-service, ordini/spi: la porta NON cambia rispetto a MG3 e MG5
public interface ScaricoMagazzino {
    void scarica(String sku, int quantita);      // lancia StockInsufficienteException
}

// order-service: il contratto HTTP di inventory-service, descritto con un'interfaccia
@HttpExchange("/api/articoli")
interface InventoryClient {
    @PostExchange("/{sku}/scarico")
    void scarica(@PathVariable String sku, @RequestBody RichiestaScarico richiesta);

    @GetExchange("/{sku}/giacenza")
    Giacenza giacenza(@PathVariable String sku);
}

record RichiestaScarico(int quantita) { }
record Giacenza(int quantita) { }

// Adattatore in uscita: sostituisce l'implementazione che prima stava nel modulo magazzino
@Component
class ScaricoMagazzinoHttp implements ScaricoMagazzino {
    private final InventoryClient client;

    ScaricoMagazzinoHttp(InventoryClient client) { this.client = client; }

    @Override
    public void scarica(String sku, int quantita) {
        try {
            client.scarica(sku, new RichiestaScarico(quantita));
        } catch (HttpClientErrorException.Conflict e) {          // 409: giacenza insufficiente
            throw new StockInsufficienteException(sku);          // errore di dominio, non HTTP
        }
    }
}

@Configuration
@ImportHttpServices(group = "inventory", types = InventoryClient.class)
class ClientConfig { }
```
```properties
# order-service: configurazione esterna, nessun indirizzo scritto nel codice
spring.application.name=order-service
spring.http.serviceclient.inventory.base-url=${INVENTORY_URL:http://localhost:8082}
```
- `CreaOrdineService` non cambia: dipende dalla porta `ScaricoMagazzino`, non da chi la implementa
- Il dominio non vede HTTP: l'adattatore traduce il 409 nello stesso errore di dominio usato prima
- L'indirizzo arriva da una variabile d'ambiente, con un valore di default per lo sviluppo
- **Attenzione**: lo scarico ora è una chiamata di rete e il `@Transactional` di `CreaOrdineService` copre solo il database di `order-service`: se lo scarico riesce e poi il commit locale fallisce, il magazzino resta scaricato. È il problema che si affronta in MG9

#### Il lato server: estrarre `magazzino` in `inventory-service`
Cosa mostra: cosa fa il servizio chiamato e in quali passi il modulo `magazzino` diventa un'applicazione.

```java
// inventory-service: adattatore in ENTRATA davanti ai casi d'uso che esistevano già nel modulo magazzino
@RestController
@RequestMapping("/api/articoli")
class ArticoliController {
    private final ScaricoConRetry scarico;            // MG5: il retry sul @Version resta dentro il servizio
    private final ArticoloRepository articoli;

    ArticoliController(ScaricoConRetry scarico, ArticoloRepository articoli) {
        this.scarico = scarico;
        this.articoli = articoli;
    }

    @PostMapping("/{sku}/scarico")
    void scarica(@PathVariable String sku, @RequestBody RichiestaScarico richiesta) {
        scarico.scarica(sku, richiesta.quantita());
    }

    @GetMapping("/{sku}/giacenza")
    Giacenza giacenza(@PathVariable String sku) {
        return articoli.findById(sku)
                .map(a -> new Giacenza(a.giacenza))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));    // 404
    }

    @ExceptionHandler(StockInsufficienteException.class)
    ResponseEntity<Void> stockInsufficiente() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();                        // il 409 che order-service traduce
    }
}
```
Come si estrae il modulo, in cinque passi:
1. Nuovo progetto Maven con una sua classe `@SpringBootApplication`
2. Dominio e persistenza del modulo si spostano senza modifiche; l'implementazione della porta `ScaricoMagazzino` sparisce (la porta appartiene a `ordini`) mentre restano i casi d'uso
3. Si aggiunge il controller, l'adattatore in entrata che espone i casi d'uso
4. Le tabelle del magazzino passano in un database `inventory` separato, con uno script di migrazione
5. In `order-service` si toglie la dipendenza dal modulo e si aggiunge `ScaricoMagazzinoHttp`

- L'API è il contratto: percorso e codici di risposta (200, 404, 409) devono coincidere tra il controller e il client in `order-service`
- Il controller traduce gli errori di dominio in codici HTTP, come l'adattatore li traduce di nuovo in errori di dominio: il dominio non vede mai HTTP, né da una parte né dall'altra
- Se i tentativi del retry di MG5 finiscono, `ObjectOptimisticLockingFailureException` arriva al controller: va tradotta in **503** e non lasciata diventare un 500 anonimo (non 409: il chiamante lo leggerebbe come "stock insufficiente")
- Dopo l'estrazione `ordini` non può più importare classi di `magazzino`: il test di architettura di MG3 lo verifica
- **Attenzione**: il `CreaOrdineConRetry` di MG5 va tolto. Ripetendo l'intero caso d'uso ripeterebbe anche la `POST` di scarico (doppio scarico): il retry sul `@Version` resta solo in `inventory-service`
- Il listener di `magazzino` su `OrdineConfermato` smette di funzionare: un evento applicativo non esce dal processo. Si ricollega con il messaging (MG7)

### Intermedio
Cosa mostra: la registrazione su Eureka, la chiamata per nome logico e un database per ogni servizio.

```xml
<!-- Spring Cloud ha il suo BOM, con una versione compatibile con Boot 4.1 -->
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.springframework.cloud</groupId>
      <artifactId>spring-cloud-dependencies</artifactId>
      <version>2025.1.2</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
<!-- registry: spring-cloud-starter-netflix-eureka-server -->
<!-- inventory-service e order-service: spring-cloud-starter-netflix-eureka-client -->
```
```java
// registry: una piccola applicazione Spring che ospita Eureka
@SpringBootApplication
@EnableEurekaServer
public class RegistryApplication {
    public static void main(String[] args) { SpringApplication.run(RegistryApplication.class, args); }
}
```
```properties
# registry (porta 8761): non si registra presso se stesso
eureka.client.register-with-eureka=false
eureka.client.fetch-registry=false

# inventory-service: si registra, ha un proprio database
spring.application.name=inventory-service
server.port=8082
eureka.client.service-url.defaultZone=${EUREKA_URL:http://localhost:8761/eureka}
spring.datasource.url=jdbc:postgresql://localhost:5432/inventory
management.endpoint.health.probes.enabled=true
```
```java
// order-service: SOSTITUISCE ClientConfig (@ImportHttpServices) dell'esempio Base: non vanno tenute entrambe
@Configuration
class InventoryClientConfig {
    // Builder normale: senza, il client Eureka userebbe quello bilanciato anche per parlare col registro
    @Bean @Primary
    RestClient.Builder restClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    // configurer: applica le personalizzazioni di Boot, comprese quelle che propagano il traceId
    @Bean @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder());
    }

    @Bean
    InventoryClient inventoryClient(@LoadBalanced RestClient.Builder builder) {
        // Client costruito a mano: le proprietà spring.http.serviceclient.* non si applicano, i timeout vanno qui
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build());
        factory.setReadTimeout(Duration.ofSeconds(2));
        var restClient = builder.requestFactory(factory).baseUrl("http://inventory-service").build();   // nome, non indirizzo
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build().createClient(InventoryClient.class);
    }
}
```
- `inventory-service` si registra all'avvio con il nome `spring.application.name` e `order-service` lo trova senza conoscerne l'indirizzo
- `@LoadBalanced` sul builder fa risolvere `inventory-service` tra le istanze registrate; con più istanze le chiamate si distribuiscono
- **Servono due builder.** Se l'unico `RestClient.Builder` è quello `@LoadBalanced`, lo usa anche il client Eureka, che cerca un servizio di nome `localhost`: errore `No instances available for localhost` e il servizio non si registra
- `order-service` e `inventory-service` hanno **database separati**: `inventory` non contiene tabelle di `ordini`, né viceversa
- Con Kubernetes Eureka non serve: bastano il nome del Service e il DNS, con la stessa interfaccia `InventoryClient`
- Se la versione di Spring Cloud non è compatibile con Boot, l'applicazione non parte e segnala `CompatibilityNotMetException`

#### Un solo client da Base ad Avanzato, e dove vanno i timeout
Cosa mostra: come i tre esempi si compongono nello stesso `InventoryClient`, senza bean duplicati.

- **Base**: `@ImportHttpServices` crea il client da proprietà, con un indirizzo fisso
- **Intermedio**: il client costruito a mano con `@LoadBalanced` **sostituisce** `ClientConfig`; tenere entrambi darebbe due bean dello stesso tipo
- **Avanzato**: non cambia il client, ma l'adattatore che lo usa (retry e limite di concorrenza)
- Le proprietà `spring.http.serviceclient.*` valgono per il gruppo creato da `@ImportHttpServices`: non si applicano a un `RestClient` costruito a mano
- Un `RestClient.Builder` definito dall'applicazione prende il posto di quello di Spring Boot: va passato da `RestClientBuilderConfigurer`, e i timeout vanno impostati sulla request factory
- Senza timeout il retry e il limite di concorrenza non servono a niente: un servizio lento blocca ogni tentativo
- Regola: un solo client per servizio, con i timeout dichiarati in un punto solo

#### Eureka: cosa succede quando un'istanza sparisce
Cosa mostra: i tempi di default del registro e come ridurli in laboratorio.

```properties
# Default: ogni quanto l'istanza segnala di essere viva (secondi)
eureka.instance.lease-renewal-interval-in-seconds=30
# Default: dopo quanto senza segnali il registro la toglie
eureka.instance.lease-expiration-duration-in-seconds=90
# Default: ogni quanto il client aggiorna la sua copia locale del registro
eureka.client.registry-fetch-interval-seconds=30
# Per il laboratorio si possono portare a 5, 15 e 5 per vedere l'effetto in pochi secondi
```
- Con i default, dal momento in cui `inventory-service` si ferma a quello in cui tutti i client smettono di vederlo possono passare circa due minuti
- In questo intervallo `order-service` può ricevere un'istanza ormai spenta: l'errore è di connessione (`ResourceAccessException`)
- Se mancano troppi heartbeat insieme, Eureka entra in *self-preservation* e smette di togliere istanze: potrebbe essere un problema di rete, non dei servizi
- Per questo timeout e retry servono anche con la discovery; con più istanze registrate, il tentativo successivo può arrivare a un'altra istanza
- Anche con i tempi ridotti non è immediato: Eureka aspetta circa il doppio della scadenza (con 15 secondi, circa 35 in tutto) e il LoadBalancer ha una sua cache (35 secondi di default, `spring.cloud.loadbalancer.cache.ttl`)
- I tempi si abbassano solo in laboratorio: in produzione si lasciano i default

### Avanzato
Cosa mostra: una lettura ripetibile con `@Retryable` e `@ConcurrencyLimit`, e perché non si fa lo stesso con la scrittura.

```java
// order-service, ordini/spi: una seconda porta, di sola lettura
public interface DisponibilitaMagazzino {
    int disponibilita(String sku);
}

@Component
class DisponibilitaMagazzinoHttp implements DisponibilitaMagazzino {
    private final InventoryClient client;

    DisponibilitaMagazzinoHttp(InventoryClient client) { this.client = client; }

    // Lettura = idempotente: si può ripetere senza rischi. Solo errori transitori, mai i 4xx
    @Retryable(
        includes = { ResourceAccessException.class, HttpServerErrorException.ServiceUnavailable.class },
        maxRetries = 2, delay = 200, multiplier = 2)       // 3 tentativi in tutto: attese di 200 e 400 ms
    @ConcurrencyLimit(10)                                  // al massimo 10 chiamate contemporanee
    @Override
    public int disponibilita(String sku) {
        return client.giacenza(sku).quantita();
    }
}

@Configuration
@EnableResilientMethods                                    // attiva @Retryable e @ConcurrencyLimit
class ResilienzaConfig { }
```
```properties
# Valgono per il client creato da @ImportHttpServices (esempio Base);
# con il client manuale dell'Intermedio i timeout sono nel codice
spring.http.serviceclient.inventory.connect-timeout=1s
spring.http.serviceclient.inventory.read-timeout=2s
```
- `includes` limita il retry agli errori transitori: un 404 o un 409 non vengono ripetuti
- Con `maxRetries = 2` i tentativi sono 3; l'attesa raddoppia a ogni tentativo
- `@ConcurrencyLimit(10)` fa aspettare le chiamate in più, invece di far cadere il servizio chiamato
- Lo **scarico** (`POST`) non ha il retry: se la risposta si perde, un secondo tentativo scarica due volte. Servirebbe una chiave di idempotenza che `inventory-service` riconosca (MG7 e MG9)
- Una chiamata remota dentro un metodo `@Transactional` tiene occupata una connessione al database per tutta la durata: conviene fare le letture remote **prima** di aprire la transazione
- Il retry funziona solo se la chiamata passa dal proxy: vale la stessa regola della self-invocation (MG4)

#### Testare l'adattatore e simulare un guasto
Cosa mostra: come provare la traduzione del 409, il retry e un servizio che si guasta a comando.

```java
// 1. L'adattatore: un server finto al posto di inventory-service, senza avviare nulla
@Test
void conflittoDiventaStockInsufficiente() {
    var builder = RestClient.builder().baseUrl("http://inventory");
    var server = MockRestServiceServer.bindTo(builder).build();
    server.expect(requestTo("http://inventory/api/articoli/ABC-1/scarico"))
          .andRespond(withStatus(HttpStatus.CONFLICT));
    var client = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(builder.build()))
            .build().createClient(InventoryClient.class);

    assertThatThrownBy(() -> new ScaricoMagazzinoHttp(client).scarica("ABC-1", 5))
            .isInstanceOf(StockInsufficienteException.class);
}

// 2. Il retry: serve il contesto Spring (agisce tramite il proxy), con il client finto che fallisce due volte
@SpringBootTest
class DisponibilitaRetryTest {
    @MockitoBean InventoryClient client;
    @Autowired DisponibilitaMagazzino magazzino;

    @Test
    void riuscitoAlTerzoTentativo() {
        when(client.giacenza("ABC-1"))
            .thenThrow(new ResourceAccessException("timeout"), new ResourceAccessException("timeout"))
            .thenReturn(new Giacenza(5));

        assertThat(magazzino.disponibilita("ABC-1")).isEqualTo(5);
        verify(client, times(3)).giacenza("ABC-1");     // 1 tentativo + 2 ripetizioni
    }
}

// 3. Per il laboratorio: un servizio che si guasta a comando
@RestController
class TariffeGuaste {
    private final AtomicInteger contatore = new AtomicInteger();

    @GetMapping("/tariffe/{zona}")
    Tariffa tariffa(@PathVariable String zona) throws InterruptedException {
        if (contatore.incrementAndGet() % 3 != 0) {                       // 2 richieste su 3: errore 503
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        Thread.sleep(1000);                                               // le altre: lente, ma entro il timeout
        return new Tariffa(zona, 450);
    }
}
```
- `MockRestServiceServer` sostituisce il servizio chiamato: è veloce e non richiede nulla di avviato, ma verifica solo l'adattatore, non l'accordo con il server vero
- Il retry si prova con il contesto Spring, perché agisce tramite il proxy: con un oggetto creato con `new` il retry non c'è (stessa regola di MG4)
- `thenThrow` seguito da `thenReturn` simula due guasti e un successo; `verify(..., times(3))` conta i tentativi
- Il simulatore usa un contatore atomico: le richieste arrivano in parallelo e un contatore normale darebbe risultati sbagliati
- Per prove più vicine alla realtà: WireMock (scenari e ritardi configurabili) oppure Testcontainers con il servizio vero

#### Osservabilità minima: log strutturati e trace ID
Cosa mostra: cosa configurare per seguire una richiesta tra `order-service` e `inventory-service`.

```properties
# Ogni riga di log diventa JSON (formato ECS)
logging.structured.format.console=ecs
# Si traccia ogni richiesta (in produzione una frazione)
management.tracing.sampling.probability=1.0
```
```text
{"@timestamp":"...","log.level":"INFO","service.name":"order-service","message":"Ordine creato","traceId":"4bf92f35...","spanId":"00f067aa..."}
{"@timestamp":"...","log.level":"INFO","service.name":"inventory-service","message":"Scarico eseguito","traceId":"4bf92f35...","spanId":"a2fb4a1d..."}
```
- Le due righe hanno lo **stesso `traceId`**: appartengono alla stessa richiesta, anche se vengono da due servizi
- Il `traceId` si propaga solo se il client HTTP è creato da un builder configurato da Boot (nell'esempio Intermedio: `RestClientBuilderConfigurer`). Con il solo `RestClient.builder()` l'header `traceparent` non parte
- Serve la dipendenza di tracing di Micrometer insieme ad Actuator
- Per cercare un errore: si prende il `traceId` dalla risposta o dal primo log e si cercano le righe con quel valore in tutti i servizi

## Cosa cambia: monolite e microservizi a confronto

Stesso caso d'uso ("crea ordine"), stesso dominio e stessa porta `ScaricoMagazzino`: cambia dove vive il magazzino e quali garanzie restano.

| Aspetto | Base (monolite, `shopflow`) | Microservizi (`shopflow-microservizi`) | Conseguenza |
|---|---|---|---|
| Chiamata al magazzino | Chiamata di metodo nella stessa JVM | Richiesta HTTP `POST /api/articoli/{sku}/scarico` tramite `InventoryClient` | La chiamata può fallire, rallentare o essere ripetuta |
| Indirizzo del magazzino | Non serve: stesso processo | Nome logico `inventory-service` risolto da Eureka, timeout nel codice | Serve discovery e timeout |
| Porta `ScaricoMagazzino` e dominio `Ordine` | Invariati | Invariati | Il dominio non cambia: cambia solo l'adattatore |
| Implementazione dello scarico | `ScaricoService` in `magazzino` | `ScaricoMagazzinoHttp` in `order-service`, con `ScaricoService` in `inventory-service` | L'implementazione esce dal monolite |
| Transazione dell'ordine | `@Transactional` copre ordine, scarico e pagamento | Copre solo il database `orders`: lo scarico è fuori | Se il pagamento fallisce dopo lo scarico, il magazzino resta scaricato (MG9) |
| Database | Uno solo (`shopflow`), tabelle condivise | Uno per servizio (`orders`, `inventory`) | Nessun `join` tra servizi: si usa l'API o un evento |
| Errore di giacenza | `StockInsufficienteException` lanciata da `ArticoloEntity` | `inventory-service` risponde 409; `ScaricoMagazzinoHttp` lo traduce nella stessa eccezione | Il dominio non vede HTTP in nessuno dei due casi |
| Conflitto di versione (`@Version`) | `CreaOrdineConRetry` ripete l'intero ordine | `ScaricoConRetry` ripete solo lo scarico dentro `inventory-service`; se si esaurisce, 503 e non 409 | Ripetere l'ordine intero farebbe doppio scarico |
| Evento `OrdineConfermato` | `PreparaSpedizione` ascolta dopo il commit, nello stesso processo | Evento locale: nessun listener in `inventory-service` (MG7) | Un evento applicativo non esce dal processo |
| Configurazione | Un `application.properties` con un solo datasource | Per servizio: nome, porta, Eureka, database da variabili d'ambiente | Ogni servizio si configura da solo |
| Log | Testuali, un processo | JSON (ECS) con `traceId` uguale tra i servizi | Per seguire una richiesta serve il trace ID |
| Test del flusso | `FlussoOrdineTest.stockInsufficienteDa409ENonLasciaTracce`: verifica che la giacenza resti 10 e che nessun ordine sia salvato | `FlussoOrdineTest.scaricoRifiutatoDa409ENonLasciaOrdini`: il magazzino è un mock, quindi verifica solo che nessun ordine sia salvato | Il magazzino non si controlla più con lo stesso test: serve un servizio vero o simulato (Testcontainers, WireMock) |

## Esercizi

### Facile
Obiettivo: in un'applicazione "Anagrafica clienti" già funzionante scrivere un client dichiarativo `@HttpExchange` per `GET /clienti/{id}` e `POST /clienti`, con l'indirizzo preso dalla configurazione. Scrivere un test che simula il servizio e verifica che un 404 produca un risultato vuoto (`Optional.empty()`) invece di un'eccezione HTTP.

### Medio
Obiettivo: in un monolite modulare "Prenotazioni hotel" con moduli `camere`, `prenotazioni` e `fatturazione` e un database unico, scegliere per iscritto quale modulo estrarre per primo, motivando la scelta con almeno tre criteri (bounded context, dati, ritmo di rilascio). Estrarre il modulo scelto in un servizio con database proprio, sostituire la chiamata diretta con una porta più un client HTTP e verificare che non resti nessuna tabella condivisa.

### Difficile
Obiettivo: da zero, due microservizi di "Consegne a domicilio".
- `tariffe-service` (8081): prezzo = 3,50 + 0,40 × km; le richieste 3, 6, 9… rispondono dopo 1 s, le altre 503
- `consegne-service` (8080): `POST /consegne` chiama tariffe con timeout, `@Retryable` (solo errori transitori), `@ConcurrencyLimit(3)` e chiave `Idempotency-Key`
- Misura: 20 richieste contemporanee con `ProvaCarico.java`, con e senza il limite; risposte scritte a 3 domande

Traccia completa: `esercizi/03_consegne-domicilio/README.md`.

## Dove si usa in ShopFlow

**Base** (percorsi relativi a `shopflow/src/main/java/com/shopflow/`, stato di fine MG5): tutto nello stesso processo
- `ordini/interno/CreaOrdineService.java:38`: `@Transactional(rollbackFor = Exception.class)` copre ordine, scarico e pagamento nella stessa transazione
- `ordini/interno/CreaOrdineService.java:54`: `publishEvent(new OrdineConfermato(...))`, ascoltato dopo il commit in `magazzino/interno/PreparaSpedizione.java:30-31`
- `magazzino/interno/ScaricoService.java:18`: implementa la porta `ScaricoMagazzino` con una chiamata di metodo, senza rete
- `magazzino/interno/ArticoloEntity.java:19`: `@Version` sull'articolo
- `ordini/interno/CreaOrdineConRetry.java:26`: `@Retryable` sul caso d'uso intero, fuori dalla transazione
- `ordini/client/ClientConfig.java:9`: `@ImportHttpServices`, il client dichiarativo verso un magazzino remoto (`application.properties:21-22`). È l'esempio *Intermedio* di MG4: non fa parte del flusso degli ordini
- `ordini/client/MagazzinoGateway.java:26` e `:35`: `@Retryable` e `@ConcurrencyLimit(10)` su quel client, usato solo dal test `MagazzinoGatewayTest`

**order-service** (`shopflow-microservizi/order-service/src/main/java/com/shopflow/`): ordini e pagamenti, con il magazzino a distanza
- `ordini/interno/CreaOrdineService.java:38`: la stessa annotazione della base, ma la transazione copre solo il database `orders`
- `ordini/interno/CreaOrdineService.java:44`: lo scarico è una chiamata di rete, fuori dalla transazione (MG9)
- `ordini/interno/CreaOrdineService.java:54`: l'evento resta nel processo: nessun listener in `inventory-service` (MG7)
- `ordini/interno/CreaOrdineConVerificaDisponibilita.java:18`: `@Primary`; le letture remote avvengono prima di `servizio.esegui` (riga 37), fuori dalla transazione
- `ordini/client/ScaricoMagazzinoHttp.java:14`: adattatore in uscita che implementa `ScaricoMagazzino` e traduce 409, 404 e 5xx (righe 27, 29, 31) in errori di dominio
- `ordini/client/InventoryClient.java:10`: `@HttpExchange("/api/articoli")`, il contratto HTTP di `inventory-service`
- `ordini/client/InventoryClientConfig.java:33`: `@LoadBalanced` sul builder; riga 47: `baseUrl("http://inventory-service")`, un nome e non un indirizzo
- `ordini/client/LetturaGiacenza.java:20` e `:23`: `@Retryable` e `@ConcurrencyLimit(10)` sulle sole letture
- `ordini/client/DisponibilitaMagazzinoHttp.java:10`: adattatore della porta di sola lettura `DisponibilitaMagazzino`
- `shopflow-microservizi/order-service/src/main/resources/application.properties:21`: registrazione su Eureka; `:24-25`: timeout in `shopflow.inventory.*`

**inventory-service** (`shopflow-microservizi/inventory-service/src/main/java/com/shopflow/inventory/`): il magazzino, con il suo database
- `ArticoliController.java:31`: `@PostMapping("/{sku}/scarico")`; righe `44-56`: gli `@ExceptionHandler` che fissano i codici 409 (solo stock insufficiente), 404 e 503 (conflitto di versione)
- `ScaricoService.java:21`: `@Transactional`, ora copre solo il database `inventory`
- `ScaricoConRetry.java:19`: `@Retryable` sul `@Version`, dentro il servizio che possiede i dati
- `ArticoloEntity.java:18`: `@Version` sull'articolo
- `PreparaSpedizione.java:28`: `registra()` non ha più un listener: nessuno la chiama finché non c'è un broker (MG7)
- `shopflow-microservizi/inventory-service/src/main/resources/application.properties:17`: registrazione su Eureka

**registry** (`shopflow-microservizi/registry/src/main/java/com/shopflow/registry/`)
- `RegistryApplication.java:9`: `@EnableEurekaServer`

**Test**
- base, `shopflow/src/test/java/com/shopflow/`: `FlussoOrdineTest.java:34` (`ordineCreatoScaricaLoStockEPreparaLaSpedizione`), `FlussoOrdineTest.java:61` (`stockInsufficienteDa409ENonLasciaTracce`), `ordini/interno/CreaOrdineServiceTest.java:34` (`ordineNonSalvatoSeScaricoFallisce`)
- order-service, `shopflow-microservizi/order-service/src/test/java/com/shopflow/ordini/client/`: `ScaricoMagazzinoHttpTest.java` (traduzione di 409, 404, 503 e timeout), `DisponibilitaRetryTest.java:50` (`gliErrori4xxNonSiRipetono`), `InventoryClientDiscoveryTest.java` (chiamata per nome logico)
- inventory-service, `shopflow-microservizi/inventory-service/src/test/java/com/shopflow/inventory/`: `ScaricoConRetryTest.java:53` (`dueScarichiConcorrentiDellUltimoPezzoNeRiesceUnoSolo`)
