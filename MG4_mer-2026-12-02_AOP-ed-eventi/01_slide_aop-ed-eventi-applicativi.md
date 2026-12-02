# AOP ed eventi applicativi

## Spiegazione teorica

**AOP: programmazione orientata agli aspetti**
- Serve a scrivere in un solo punto ciò che altrimenti si ripete in molti metodi: log, misura dei tempi, audit, transazioni, sicurezza, retry (le cosiddette *preoccupazioni trasversali*)
- **Aspect**: la classe che contiene la logica trasversale
- **Join point**: il punto in cui l'aspect può intervenire. In Spring AOP è sempre l'esecuzione di un metodo di un bean Spring
- **Pointcut**: l'espressione che seleziona i metodi interessati (per nome, package o annotazione)
- **Advice**: il codice eseguito: `@Before`, `@After`, `@AfterReturning`, `@AfterThrowing`, `@Around` (circonda la chiamata e decide se e quando eseguirla)

```java
@Aspect                                                          // Aspect: la classe con la logica trasversale
@Component
public class LogAspect {

    @Pointcut("execution(* com.shopflow.ordini..*Service.*(..))")  // Pointcut: quali metodi intercettare
    void servizi() {}

    @Around("servizi()")                                         // Advice: il codice eseguito attorno al metodo
    public Object tracia(ProceedingJoinPoint chiamata) throws Throwable {
        // Join point: ogni esecuzione di un metodo che corrisponde al pointcut è un join point
        return chiamata.proceed();
    }
}
```
- Con Spring Boot 4 per scrivere un `@Aspect` serve lo starter `spring-boot-starter-aspectj` (il vecchio `spring-boot-starter-aop` è stato rinominato)

**Scrivere il pointcut: la stringa dentro `execution(...)`**
- Il pointcut è una stringa che risponde a una domanda: "su quali metodi devo intervenire?". Spring la legge all'avvio e la confronta con tutti i metodi dei bean
- Se la stringa non corrisponde a nessun metodo, l'aspect **non scatta e non dà errori**: è l'errore più comune, quindi va verificato (vedi il test negli esempi)
- Forma di `execution`, con i pezzi tra `[ ]` opzionali:

```
execution( [modificatori] tipoRitorno [tipoDichiarante.]nomeMetodo(parametri) [throws] )
```

- Il tipo di ritorno è obbligatorio: se non si vuole limitarlo si scrive `*`
- Spring AOP intercetta solo l'esecuzione di metodi di bean: per questo `execution` è il designatore più usato

| Simbolo | Significato | Esempio | Cosa seleziona |
|---|---|---|---|
| `*` (da solo) | un elemento qualsiasi: un tipo, un nome, un parametro | `execution(* ...)` | qualsiasi tipo di ritorno |
| `*` dentro un nome | una parte di nome, con qualcosa al posto dell'asterisco | `*Service`, `salva*`, `get*Id` | nomi che finiscono, iniziano o contengono quella parte |
| `..` dentro un package | il package indicato **e tutti i sotto-package** | `com.shopflow..` | `com.shopflow`, `com.shopflow.ordini`, `com.shopflow.ordini.interno`... |
| `..` dentro i parametri | **zero o più** parametri, di qualsiasi tipo | `(..)` | qualsiasi lista di argomenti, anche vuota |
| `(*)` | **esattamente un** parametro, di qualsiasi tipo | `*(*)` | metodi con un solo argomento |
| `(String, ..)` | primo parametro `String`, poi qualsiasi altro | `*(String, ..)` | metodi che iniziano con un argomento stringa |
| `Tipo+` | quel tipo **e tutti i suoi sottotipi** | `com.shopflow.Repository+` | implementazioni di un'interfaccia |
| `&&`, `\|\|`, `!` | "e", "oppure", "non" | `servizi() && !getter()` | combinazioni di pointcut |

Altri designatori utili, da usare insieme a `execution` o da soli:
- `within(com.shopflow.ordini..*)`: tutti i metodi di tutti i tipi di un package (più semplice quando non servono dettagli sulla firma)
- `@annotation(org.springframework...Transactional)`: i metodi che hanno quell'annotazione
- `@within(Audited)`: i metodi di classi che hanno quell'annotazione
- `bean(*Service)`: i bean il cui nome finisce per `Service`

**Esempi semplici di pointcut** (solo la stringa, da mettere in `@Before`, `@Around`, ecc.)

```
execution(* com.shopflow.ordini.OrdineService.*(..))
```
Tutti i metodi di una sola classe, qualsiasi visibilità, ritorno e argomenti.

```
execution(* com.shopflow.ordini..*(..))
```
Tutti i metodi di qualsiasi classe nel package `ordini` e nei sotto-package.

```
execution(* *..*Service.*(..))
```
Tutti i metodi delle classi il cui nome finisce per `Service`, in qualsiasi package. Il primo `*` è il tipo di ritorno, `*..*Service` è "un package qualsiasi, poi una classe che finisce per Service".

```
execution(* salva*(..))
```
Tutti i metodi, di qualsiasi classe, il cui nome inizia con `salva` (`salvaOrdine`, `salvaCliente`...).

```
execution(* *(String, ..))
```
Tutti i metodi, di qualsiasi classe, il cui primo argomento è una `String`.

```
execution(* *(*))
```
Tutti i metodi che hanno esattamente un argomento.

```
execution(public * *(..))
```
Tutti i metodi pubblici di tutte le classi: molto ampio, di solito è meglio restringerlo a un package.

```
execution(* com.shopflow..*Service.*(..)) && !execution(* *.get*(..))
```
Tutti i metodi dei servizi **tranne i getter** (`getXxx`). Qui si vede la combinazione con `&&` e `!`.

**Dare un nome al pointcut con `@Pointcut`**
```java
@Pointcut("execution(* com.shopflow.ordini..*Service.*(..))")
void servizi() {}                          // il corpo è vuoto: serve solo come etichetta riusabile

@Around("servizi()")                       // si usa il nome, invece di ripetere la stringa
public Object misura(ProceedingJoinPoint chiamata) throws Throwable { /* ... */ }

@Before("servizi() && !execution(* *.get*(..))")
public void prima(JoinPoint punto) { /* ... */ }
```

**Errori tipici nella stringa**
- `execution(* Service.*(..))` non trova `com.shopflow.Service`: senza package il nome va cercato nel package di default. Per trovare una classe in un package serve il nome completo o `*..`
- `execution(public *(..))` non è valido: il tipo di ritorno va sempre scritto (anche come `*`)
- `..` nel package (sotto-package) e `..` nei parametri (zero o più argomenti) hanno significati diversi: non confonderli
- Un nome sbagliato non dà errore: l'aspect semplicemente non scatta. Per verificarlo si scrive un test, come nell'esempio di `AuditAspectTest`

**Come funziona davvero: il proxy**
- Spring non modifica la classe: avvolge il bean in un **proxy** che ha lo stesso aspetto e intercetta le chiamate. È il pattern **Proxy**; aggiungere comportamento attorno a un metodo è il pattern **Decorator**
- Il proxy è creato su una sottoclasse (CGLIB), di default in Spring Boot, oppure su un'interfaccia (proxy dinamico JDK)
- `@Transactional`, `@Cacheable`, `@Retryable` e `@ConcurrencyLimit` funzionano tutti così

**Il limite della self-invocation**
- Se un metodo chiama un altro metodo *della stessa classe* (`this.altro()`), la chiamata non passa dal proxy: transazione, cache o retry **non si applicano**
- Per lo stesso motivo non vengono intercettati i metodi `private` e quelli di classi o metodi `final`
- Soluzione tipica: spostare il metodo in un altro bean e iniettarlo

**Il collegamento tra AOP e `@Transactional`**
- `@Transactional` non è una funzione a parte del framework: è un **aspect che Spring ha già scritto per noi**. Quando vediamo "il proxy avvolge il bean", stiamo descrivendo proprio il meccanismo con cui la transazione viene aperta e chiusa
- Ogni concetto AOP ha un corrispondente preciso:

| Concetto AOP | In `@Transactional` |
|---|---|
| Aspect | l'interceptor delle transazioni, scritto da Spring |
| Pointcut | "i metodi (o le classi) annotati con `@Transactional`" |
| Join point | la chiamata a un metodo del bean |
| Advice | prima del metodo: apre la transazione. Dopo: fa `commit` se tutto è andato bene, `rollback` se è stata lanciata un'eccezione |
| Proxy | il bean avvolto, che contiene l'aspect |

- Quindi `@Transactional` su un metodo **non fa nulla da solo**: funziona perché il proxy lo chiama *attorno* al metodo reale
- Per questo valgono le stesse regole viste sopra: se la chiamata non passa dal proxy (`this.metodo()`, metodo `private`), l'advice non parte e **nessuna transazione viene aperta**
- Il flusso di una chiamata da fuori:

```
chiamante ──► PROXY di OrdineService
                 │ 1. advice prima: apre la transazione
                 │ 2. esegue il metodo reale (crea, salva righe...)
                 │ 3. advice dopo: commit, oppure rollback se c'è un'eccezione
                 ▼
            risultato o eccezione torna al chiamante
```

- Lo stesso meccanismo di `@Audited`: un'annotazione-marcatore, un aspect che la cerca, un pointcut che la seleziona. La differenza è solo chi ha scritto l'aspect

| | `@Audited` (scritto da noi) | `@Transactional` (scritto da Spring) |
|---|---|---|
| Annotazione | `@Audited` | `@Transactional` |
| Aspect | `AuditAspect` | interceptor interno di Spring |
| Pointcut | `@annotation(audited)` | metodi o classi con `@Transactional` |
| Advice | `@AfterReturning` | apre la transazione, poi commit o rollback |

- Le regole su quando Spring fa rollback (solo per eccezioni `RuntimeException` ed `Error`, per default) sono nella MG5: qui interessa il meccanismo

**Resilienza nel core di Spring Framework 7**
- `@EnableResilientMethods` su una classe di configurazione attiva `@Retryable` e `@ConcurrencyLimit`
- `@Retryable` riprova un metodo che lancia un'eccezione: `maxRetries` sono i tentativi *dopo* il primo, `delay` l'attesa, `multiplier` la crescita esponenziale, `jitter` una variazione casuale, `includes` limita le eccezioni che fanno riprovare
- `@ConcurrencyLimit` limita le chiamate contemporanee a un metodo

**Eventi applicativi: il pattern Observer**
- Un componente **pubblica** un evento (`ApplicationEventPublisher`), altri lo **ascoltano** (`@EventListener`) senza che chi pubblica li conosca
- Un evento può essere un qualsiasi oggetto: di solito un `record` immutabile
- Per default l'ascolto è **sincrono**: stesso thread e stessa transazione di chi pubblica; un'eccezione del listener risale a chi ha pubblicato
- `@TransactionalEventListener` esegue il listener in una fase della transazione, per default **dopo il commit**; se non c'è transazione l'evento viene scartato

## Esempi teorici di utilizzo

- **Misurare i tempi dei servizi**: un solo aspect misura la durata di tutti i metodi dei servizi di un modulo, senza toccare il loro codice
- **Audit delle operazioni importanti**: un'annotazione `@Audited` su un metodo basta a registrare chi ha fatto cosa, senza scrivere il log in ogni metodo
- **Chiamate a servizi esterni instabili**: un servizio che risponde a volte con un errore temporaneo si richiama con `@Retryable` e un'attesa crescente, invece di un ciclo scritto a mano in ogni punto
- **Proteggere una risorsa lenta**: un servizio di calcolo che regge al massimo 10 richieste insieme si protegge con `@ConcurrencyLimit`
- **Capire perché "la transazione non parte"**: un metodo `@Transactional` richiamato da un altro metodo della stessa classe non apre nessuna transazione, e conoscere il proxy spiega il motivo
- **Disaccoppiare i moduli**: `ordini` pubblica `OrdineConfermato` e `magazzino` lo ascolta, senza che `ordini` conosca `magazzino`
- **Non inviare notifiche per ordini annullati**: un'e-mail di conferma inviata prima del commit parte anche se la transazione poi fallisce; ascoltare l'evento dopo il commit evita il problema

## Esempi di codice

### Base
Cosa mostra: un aspect `@Around` che misura il tempo dei servizi del modulo `ordini`.

```xml
<!-- pom.xml: necessario per usare @Aspect con Spring Boot 4 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-aspectj</artifactId>
</dependency>
```

```java
@Aspect                                   // questa classe contiene logica trasversale
@Component                                // deve essere un bean Spring per essere applicata
public class TempiAspect {

    private static final Logger log = LoggerFactory.getLogger(TempiAspect.class);

    // Pointcut: i metodi pubblici delle classi *Service del modulo ordini
    @Around("execution(public * com.shopflow.ordini.interno..*Service.*(..))")
    public Object misura(ProceedingJoinPoint chiamata) throws Throwable {
        long inizio = System.nanoTime();
        try {
            return chiamata.proceed();    // esegue il metodo vero; senza questa riga non viene eseguito
        } finally {
            long ms = (System.nanoTime() - inizio) / 1_000_000;
            log.info("{} eseguito in {} ms", chiamata.getSignature().toShortString(), ms);
        }
    }
}
```
- L'aspect si scrive una volta e si applica a tutti i metodi che corrispondono al pointcut
- `@Around` decide se, quando e quante volte eseguire il metodo, tramite `proceed()`
- Il `finally` garantisce che il tempo venga registrato anche se il metodo lancia un'eccezione
- I servizi non contengono nulla di relativo alla misura dei tempi

**Come si legge `execution(public * com.shopflow.ordini.interno..*Service.*(..))`**

| Pezzo | Significato |
|---|---|
| `execution(...)` | seleziona le esecuzioni di metodo |
| `public` | solo metodi pubblici |
| `*` | qualsiasi tipo di ritorno |
| `com.shopflow.ordini.interno..*Service` | classi il cui nome finisce per `Service`, nel package `interno` e nei suoi sotto-package (`..`) |
| `.*(..)` | qualsiasi metodo, con qualsiasi argomento |

- Altri selettori: `@annotation(Audited)` (metodi con un'annotazione), `within(com.shopflow.ordini..*)` (tutto un package), `bean(*Service)` (bean per nome)
- Si combinano con `&&`, `||` e `!`

### Intermedio
Cosa mostra: `@Retryable` e `@ConcurrencyLimit` su un gateway, e il limite della self-invocation.

```java
@Configuration
@EnableResilientMethods                  // attiva @Retryable e @ConcurrencyLimit
class ResilienzaConfig {}

@Service
class MagazzinoGateway {
    private final MagazzinoClient client;
    MagazzinoGateway(MagazzinoClient client) { this.client = client; }

    @Retryable(
        includes = ResourceAccessException.class,   // riprova solo per timeout e problemi di rete
        maxRetries = 3,                              // 3 tentativi dopo il primo: 4 chiamate in tutto
        delay = 200, multiplier = 2,                 // attese di circa 200, 400, 800 ms
        maxDelay = 2000, jitter = 50)                // tetto massimo e variazione casuale
    public Giacenza giacenza(String sku) {
        return client.giacenza(sku, null);
    }

    @ConcurrencyLimit(10)                            // al massimo 10 chiamate contemporanee
    public Riserva riserva(RichiestaRiserva richiesta) {
        return client.riserva(richiesta);
    }
}
```

```java
// ERRORE tipico: self-invocation
@Service
class ReportService {

    public void giacenzeDi(List<String> sku) {
        sku.forEach(this::dettaglio);        // chiamata su this: NON passa dal proxy, nessun retry!
    }

    @Retryable(maxRetries = 2)
    public Giacenza dettaglio(String sku) { /* ... */ }
}

// CORREZIONE: il metodo con @Retryable sta in un altro bean, iniettato
@Service
class ReportService {
    private final MagazzinoGateway gateway;  // chiamata attraverso il proxy: il retry funziona
    // ...
    public void giacenzeDi(List<String> sku) { sku.forEach(gateway::giacenza); }
}
```
- Il retry è un'annotazione sul metodo: il codice del servizio non contiene cicli o `try/catch` per ripetere la chiamata
- `maxRetries = 3` significa 4 tentativi in tutto: il primo più 3 ripetizioni
- `includes` evita di riprovare errori che non passano ripetendo (per esempio una richiesta non valida)
- Chiamare un metodo annotato da un'altra classe passa dal proxy; chiamarlo con `this` no
- Lo stesso vale per `@Transactional` e `@Cacheable`

**Un aspect che scatta solo sui metodi con la propria annotazione**
```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)             // senza RUNTIME l'aspect non vede l'annotazione
public @interface Audited { String azione(); }

@Aspect
@Component
class AuditAspect {
    private final RegistroAudit registro;
    AuditAspect(RegistroAudit registro) { this.registro = registro; }

    // "audited" è il parametro del metodo: dà accesso ai valori dell'annotazione
    @AfterReturning(pointcut = "@annotation(audited)", returning = "esito")
    void registra(JoinPoint punto, Audited audited, Object esito) {
        registro.scrivi(audited.azione(), punto.getSignature().getName(), esito);
    }
}

@Service
class CreaOrdineService {
    @Audited(azione = "CREA_ORDINE")            // basta questa riga sul metodo
    public OrdineId esegui(RichiestaOrdine richiesta) { /* ... */ }
}
```
- `@annotation(audited)` seleziona i metodi annotati, senza elencare package o nomi di classi
- `@AfterReturning` scatta solo se il metodo termina senza eccezioni e permette di leggere il risultato
- Si sceglie l'advice più semplice che basta: `@Before` prima del metodo, `@AfterThrowing` se lancia un'eccezione, `@After` come un `finally`
- `@Around` serve quando bisogna decidere se eseguire il metodo, ripeterlo o misurarlo

**Due test: chiamata da un altro bean e chiamata con `this`**
```java
// in CreaOrdineService, solo per dimostrare il limite
public OrdineId eseguiDaDentro(RichiestaOrdine richiesta) {
    return this.esegui(richiesta);               // self-invocation: salta il proxy
}
```
```java
@SpringBootTest
class AuditAspectTest {
    @MockitoBean RegistroAudit registro;         // collaboratore dell'aspect, sostituito da un mock
    @Autowired CreaOrdineService servizio;       // il bean iniettato è il proxy

    @Test
    void chiamataEsternaVieneRegistrata() {
        servizio.esegui(richiestaValida());
        verify(registro).scrivi(eq("CREA_ORDINE"), any(), any());     // l'aspect è scattato
    }

    @Test
    void autoChiamataNonVieneRegistrata() {
        servizio.eseguiDaDentro(richiestaValida());
        verify(registro, never()).scrivi(any(), any(), any());        // l'aspect è stato saltato
    }
}
```
- L'aspect si testa verificando ciò che fa, non leggendo i log
- Il bean iniettato nel test è il proxy: la chiamata da fuori lo attraversa
- Nella seconda chiamata il flusso passa da `this` e il proxy non interviene

**AOP e `@Transactional`: il meccanismo reso esplicito**
```java
// SOLO ILLUSTRATIVO: non va scritto nel progetto. È la logica che Spring applica per @Transactional,
// riscritta come aspect per mostrare il collegamento. Spring usa un Advisor interno, con la stessa logica.
@Aspect
@Component
class TransazioneComeAspect {

    @Around("@annotation(org.springframework.transaction.annotation.Transactional)")
    public Object gestisci(ProceedingJoinPoint chiamata) throws Throwable {
        apriTransazione();                      // advice "prima": la transazione inizia
        try {
            Object esito = chiamata.proceed();  // il metodo reale: crea l'ordine, salva le righe...
            commit();                           // tutto è andato bene: le modifiche diventano definitive
            return esito;
        } catch (Throwable e) {
            rollback();                         // eccezione: le modifiche vengono annullate
            throw e;                            // l'eccezione continua a salire verso il chiamante
        }
    }
}
```
- Il pointcut `@annotation(...)` è lo stesso tipo visto nella sezione sul pointcut
- `proceed()` è il punto in cui il metodo reale viene eseguito: prima della chiamata la transazione è aperta, dopo c'è commit o rollback
- Nel progetto basta `@Transactional` sul metodo: Spring fa al posto nostro tutto il codice sopra

**Verificare che la transazione esista davvero**
```java
@Service
class ReportService {

    public void esporta() {
        aggiornaStato();                        // this.aggiornaStato(): salta il proxy
    }

    @Transactional
    public void aggiornaStato() {
        // TransactionSynchronizationManager dice se il proxy ha aperto una transazione
        System.out.println(TransactionSynchronizationManager.isActualTransactionActive());
    }
}
```
```java
@SpringBootTest
class TransazioneProxyTest {
    @Autowired ReportService servizio;          // il proxy

    @Test
    void chiamataDaFuoriApreLaTransazione() {
        servizio.aggiornaStato();               // passa dal proxy: stampa true
    }

    @Test
    void autoChiamataNonApreLaTransazione() {
        servizio.esporta();                     // dentro esporta() la chiamata è con this: stampa false
    }
}
```
- Con `this.aggiornaStato()` l'annotazione `@Transactional` è presente ma non ha effetto: se dentro il metodo lanciamo un'eccezione dopo un `UPDATE`, il database non fa rollback
- Rimedio: spostare `aggiornaStato()` in un altro bean e iniettarlo, come per il retry
- Il test misura il fatto, non lo deduce: è il modo più rapido per capire se un `@Transactional` sta funzionando

### Avanzato
Cosa mostra: l'evento `OrdineConfermato` pubblicato da `ordini` e ascoltato da `magazzino` dopo il commit.

```java
// ordini (package API): l'evento è un record immutabile
public record OrdineConfermato(OrdineId id, Instant quando) {}

// ordini/interno: pubblica l'evento dentro la transazione
@Service
class ConfermaOrdineService {
    private final OrdineRepository ordini;
    private final ApplicationEventPublisher eventi;      // il publisher è offerto da Spring

    ConfermaOrdineService(OrdineRepository ordini, ApplicationEventPublisher eventi) {
        this.ordini = ordini;
        this.eventi = eventi;
    }

    @Transactional
    public void conferma(OrdineId id) {
        var ordine = ordini.trova(id).orElseThrow();
        ordine.conferma();
        ordini.salva(ordine);
        eventi.publishEvent(new OrdineConfermato(id, Instant.now()));   // chi ascolta non è noto qui
    }
}

// magazzino/interno: ascolta l'evento
@Component
class RiservaStock {

    // Parte solo dopo il commit: se la transazione di ordini fallisce, questo codice non gira
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)   // serve una nuova transazione per scrivere
    void su(OrdineConfermato evento) {
        // riserva lo stock per l'ordine evento.id()
    }
}
```
- `ordini` pubblica l'evento senza conoscere `magazzino`: la dipendenza va solo da `magazzino` verso `ordini`
- `@TransactionalEventListener` aspetta il commit, quindi non scatta per ordini poi annullati
- Dopo il commit la transazione originale è chiusa: per scrivere sul database serve `REQUIRES_NEW`
- Con `@EventListener` semplice l'ascolto sarebbe sincrono e nella stessa transazione: un errore del listener annullerebbe anche l'ordine

**Il limite di `@TransactionalEventListener`**
```java
@Transactional
public void conferma(OrdineId id) {
    // ... salva l'ordine
    eventi.publishEvent(new OrdineConfermato(id, Instant.now()));
}                                                // COMMIT: l'ordine è ormai confermato

@TransactionalEventListener
@Transactional(propagation = Propagation.REQUIRES_NEW)
void su(OrdineConfermato evento) {
    throw new IllegalStateException("magazzino non raggiungibile");   // viene registrato nel log, non risale
}
```
- Dopo il commit l'ordine non si annulla: un errore del listener non arriva a chi ha pubblicato
- Il magazzino resta senza prenotazione, e i due moduli diventano incoerenti
- Se l'applicazione si ferma tra commit e listener, l'evento (che sta solo in memoria) va perso
- Rimedio: salvare l'evento nella stessa transazione dell'ordine e ripubblicarlo se non è stato gestito (registro eventi di Spring Modulith in MG5, transactional outbox in MG9)

## Approfondimenti

- **Spring Framework, Proxying Mechanisms**: https://docs.spring.io/spring-framework/reference/core/aop/proxying.html. La documentazione ufficiale del proxy e del limite della self-invocation. Da leggere dopo la sezione sul proxy.
- **AspectJ Programming Guide, Pointcuts**: https://eclipse.dev/aspectj/doc/released/progguide/semantics-pointcuts.html. Il riferimento completo della sintassi del pointcut. Attenzione: la guida contiene anche designatori (`call`, `get`, `set`) che Spring AOP non supporta.
- **Baeldung, Spring AOP method call within the same class**: https://www.baeldung.com/spring-aop-method-call-within-same-class. Esempi pratici del problema della self-invocation.
- **DEV, The AOP secret behind @Transactional**: https://dev.to/headf1rst/the-aop-secret-behind-transactional-you-cant-ignore-4l6d. Un articolo sul collegamento tra AOP e `@Transactional`. Da leggere con cautela.

## Esercizi

### Facile
Obiettivo: in un'applicazione "Prenotazioni ristorante" creare un'annotazione `@Loggato` e un aspect che, per ogni metodo annotato, scriva nel log il nome, gli argomenti e la durata della chiamata. Scrivere un test che verifichi che il log compare chiamando il metodo da un altro bean e non compare quando lo stesso metodo è chiamato con `this`.

### Medio
Obiettivo: per un client di un "Servizio meteo" che a volte fallisce con un timeout, scrivere a mano un retry con un aspect `@Around` e un'annotazione `@Riprova(tentativi = 3)`. Sostituirlo poi con `@Retryable` di Spring Framework 7 e confrontare numero di tentativi e tempi di attesa nei due casi con un test.

### Difficile
Obiettivo: in un'applicazione "Iscrizione a un corso", pubblicare l'evento `IscrizioneConfermata` quando l'iscrizione è registrata e inviare un'e-mail di benvenuto (simulata) solo dopo il commit. Scrivere due test: nel primo l'iscrizione va a buon fine e l'e-mail parte; nel secondo la transazione fallisce dopo la pubblicazione dell'evento e l'e-mail non parte.

## Dove si usa in ShopFlow

Percorsi relativi a `MG2_lun-2026-11-23_Spring-Boot-3.5-a-4.1.2/shopflow-boot35/src/main/java/com/shopflow/`

**Aspect e pointcut (AOP)**
- `comune/audit/AuditAspect.java`: aspect `@Aspect` con `@AfterReturning(pointcut = "@annotation(audited)")`, come nell'esempio *Un aspect che scatta solo sui metodi con la propria annotazione*
- `comune/audit/Audited.java`: l'annotazione `@Audited` con `@Retention(RUNTIME)`
- `ordini/interno/CreaOrdineService.java:37`: `@Audited(azione = "CREA_ORDINE")` sul metodo `esegui`
- `ordini/interno/TempiAspect.java:18`: `@Around("execution(public * com.shopflow.ordini.interno..*Service.*(..))")`, l'aspect che misura i tempi dei servizi del modulo `ordini` (esempio *Base*)
- `src/test/java/com/shopflow/ordini/interno/AuditAspectTest.java`: verifica che l'aspect scatti da fuori e non per la self-invocation (test *chiamataEsternaVieneRegistrata* e *autoChiamataNonVieneRegistrata*)

**Transazioni (`@Transactional`)**
- `ordini/interno/CreaOrdineService.java:38`: `@Transactional(rollbackFor = Exception.class)` sul caso d'uso `esegui`. Il `rollbackFor` serve perché `PagamentoRifiutatoException` è un'eccezione controllata (`pagamenti/PagamentoRifiutatoException.java`)
- `ordini/interno/OrdineJpaAdapter.java:28`: `@Transactional` sul metodo `salva`, che si unisce alla transazione del caso d'uso (propagazione REQUIRED)
- `ordini/interno/RegistroTentativi.java:25`: `@Transactional(propagation = Propagation.REQUIRES_NEW)` sul metodo `registra`, che scrive il tentativo in una transazione separata
- `magazzino/interno/ScaricoService.java:18`: `@Transactional` sul metodo `scarica`, che implementa la porta `ordini/spi/ScaricoMagazzino`
- `ordini/interno/OrdineQueryService.java:23` e `:28`: `@Transactional(readOnly = true)` sui metodi di lettura `v1` e `v2`

**Resilienza (`@Retryable` e `@ConcurrencyLimit`)**
- `comune/ResilienzaConfig.java:8`: `@EnableResilientMethods`, senza la quale `@Retryable` e `@ConcurrencyLimit` non hanno effetto
- `ordini/client/MagazzinoGateway.java:25`: `@Retryable` su `giacenza`, con `includes = ResourceAccessException.class` (esempio *Intermedio*)
- `ordini/client/MagazzinoGateway.java:34`: `@ConcurrencyLimit(10)` su `riserva`
- `ordini/interno/CreaOrdineConRetry.java:26`: `@Retryable(includes = ObjectOptimisticLockingFailureException.class, maxRetries = 3, delay = 50)` sul metodo `esegui`, che chiama `CreaOrdineService` attraverso il proxy

**Eventi applicativi**
- `ordini/OrdineConfermato.java`: il `record` dell'evento, nel package API del modulo `ordini`
- `ordini/interno/CreaOrdineService.java:54`: `eventi.publishEvent(new OrdineConfermato(...))`, pubblicato dentro la transazione (esempio *Avanzato*)
- `magazzino/interno/PreparaSpedizione.java:30-31`: `@TransactionalEventListener` con `@Transactional(propagation = Propagation.REQUIRES_NEW)` sul metodo `su`. Il magazzino ascolta l'evento solo dopo il commit di `ordini`, e il commento nel file ricorda che il listener deve essere idempotente
