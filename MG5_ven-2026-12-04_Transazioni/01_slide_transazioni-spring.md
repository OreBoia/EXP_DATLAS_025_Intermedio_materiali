# Transazioni con Spring

## Spiegazione teorica

**Cos'è una transazione**
- Un gruppo di operazioni sul database che riesce **tutto insieme o non riesce affatto**: è la *unit of work* (unità di lavoro)
- Con JPA, lo stato modificato degli oggetti si scrive sul database al commit: dentro una transazione un'entità modificata viene aggiornata anche senza chiamare `save()` (*dirty checking*)

**ACID: le quattro garanzie**
- **Atomicità**: tutto o niente
- **Consistenza**: si passa da uno stato valido a un altro stato valido (vincoli, chiavi, regole)
- **Isolamento**: le transazioni concorrenti non si disturbano a vicenda, in misura configurabile
- **Durabilità**: ciò che è stato confermato (commit) sopravvive a un arresto

**Anomalie di isolamento**
- **Dirty read**: leggere dati non ancora confermati da un'altra transazione
- **Non-repeatable read**: rileggere la stessa riga e trovarla cambiata
- **Phantom read**: rieseguire una query e trovare righe nuove o sparite
- **Lost update**: due transazioni modificano la stessa riga e una cancella la modifica dell'altra
- Il default di PostgreSQL è `READ COMMITTED`: niente dirty read, ma restano le altre anomalie

**`@Transactional`: transazioni dichiarative**
- Si mette su un metodo (o una classe) del servizio: Spring apre la transazione prima del metodo e fa commit all'uscita; è un proxy (MG4)
- **Rollback di default** solo per `RuntimeException` ed `Error`; per le eccezioni *controllate* (`Exception`) la transazione va in **commit**. Si cambia con `rollbackFor` e `noRollbackFor`
- **`readOnly = true`** dichiara che il metodo non scrive: Hibernate salta il controllo delle modifiche e alcuni database rifiutano le scritture
- **Propagation**: cosa fare se esiste già una transazione
  - `REQUIRED` (default): si unisce a quella esistente, altrimenti ne crea una
  - `REQUIRES_NEW`: sospende quella esistente e ne crea una indipendente, con commit e rollback propri
  - altri valori (`MANDATORY`, `SUPPORTS`, `NOT_SUPPORTED`, `NEVER`, `NESTED`) si usano di rado
- Se un metodo interno in `REQUIRED` lancia un'eccezione, la transazione condivisa è segnata *rollback-only*: anche se il chiamante la intercetta, il commit finale fallisce con `UnexpectedRollbackException`

**Quando `@Transactional` non funziona**
- **Self-invocation**: chiamata con `this` dalla stessa classe (il proxy viene saltato)
- **Eccezione controllata** lanciata dal metodo: commit invece di rollback
- **Metodo `private`**, `static` o `final`: il proxy non lo intercetta. Con le classi (il default di Spring Boot) da Spring 6 funzionano anche i metodi `protected` e package-private; con i proxy su interfaccia il metodo deve essere `public`
- **Eccezione catturata** nel metodo con un `try/catch` che non la rilancia: Spring non la vede e fa commit
- **Oggetto creato con `new`** invece che iniettato: non c'è nessun proxy
- **Altro thread**: la transazione è legata al thread che l'ha aperta

**Lock ottimistico con `@Version`**
- Si aggiunge un campo `@Version` all'entità: Hibernate lo incrementa a ogni modifica e aggiorna la riga solo se la versione è quella letta
- Se un'altra transazione ha modificato la riga nel frattempo, il commit fallisce con `ObjectOptimisticLockingFailureException`: la modifica perduta viene evitata, e si può riprovare o avvisare l'utente
- Non blocca nessuno durante la lettura: adatto quando i conflitti sono rari

**Eventi e transazioni**
- Un evento va elaborato solo se la transazione è confermata: `@TransactionalEventListener` (MG4)
- Il registro degli eventi di Spring Modulith salva l'evento nella stessa transazione del lavoro che lo ha generato e lo marca come completato quando il listener termina bene; quelli non completati si possono ripubblicare. È il primo passo verso il transactional outbox (MG9)

## Esempi teorici di utilizzo

- **Creare un ordine e scaricare il magazzino insieme**: se lo scarico fallisce, l'ordine non deve restare salvato; una transazione garantisce che le due scritture riescano o falliscano insieme
- **Bonifico tra due conti**: l'addebito e l'accredito devono essere atomici, altrimenti il denaro sparisce o si duplica
- **Un tentativo fallito che va comunque registrato**: il log dei tentativi respinti deve restare anche se l'operazione principale fa rollback, quindi serve una transazione indipendente (`REQUIRES_NEW`)
- **Un errore "previsto" che non annulla nulla per sbaglio**: un metodo che lancia un'eccezione controllata di dominio (pagamento rifiutato) salva comunque i dati, a meno di configurare `rollbackFor`
- **Due operatori modificano la stessa giacenza**: senza controllo l'ultimo salvataggio cancella il precedente (lost update); `@Version` fa fallire il secondo e permette di riprovare
- **Report e consultazioni**: una query di sola lettura con `readOnly = true` evita lavoro inutile a Hibernate
- **Notificare solo ordini confermati**: un'e-mail inviata prima del commit parte anche se la transazione poi fallisce; si aspetta il commit e si salva l'evento nel registro per non perderlo

## Esempi di codice

### Base
Cosa mostra: la creazione di un ordine con scarico del magazzino in un'unica transazione.

```java
// ordini/spi: porta in uscita, implementata dal modulo magazzino (vedi MG3)
public interface ScaricoMagazzino {
    void scarica(String sku, int quantita);       // lancia StockInsufficienteException (RuntimeException)
}

@Service
class CreaOrdineService {
    private final OrdineRepository ordini;
    private final ScaricoMagazzino magazzino;

    CreaOrdineService(OrdineRepository ordini, ScaricoMagazzino magazzino) {
        this.ordini = ordini;
        this.magazzino = magazzino;
    }

    @Transactional                                // apre la transazione all'ingresso, commit all'uscita
    public OrdineId esegui(RichiestaOrdine richiesta) {
        var ordine = Ordine.crea(richiesta);
        ordini.salva(ordine);                     // scrittura 1: l'ordine
        ordine.righe().forEach(r ->
            magazzino.scarica(r.sku(), r.quantita()));    // scrittura 2: se lancia, rollback di TUTTO
        return ordine.id();
    }
}
```
- Le due scritture fanno parte della stessa transazione: o riescono entrambe o nessuna
- Se `scarica()` lancia una `RuntimeException`, Spring annulla anche il salvataggio dell'ordine
- L'implementazione in `magazzino` è `REQUIRED` per default e si unisce alla stessa transazione
- Il servizio non contiene né `begin` né `commit` né `rollback`

#### Attenzione ai test: `@Transactional` sul test nasconde i problemi
Cosa mostra: come verificare davvero il rollback, senza la transazione automatica dei test.

```java
@SpringBootTest                                   // niente @Transactional sulla classe di test!
class CreaOrdineServiceTest {
    @Autowired CreaOrdineService servizio;
    @Autowired JdbcClient jdbc;
    @MockitoBean ScaricoMagazzino magazzino;      // simula uno scarico che fallisce

    @Test
    void ordineNonSalvatoSeScaricoFallisce() {
        doThrow(new StockInsufficienteException("ABC-1"))
            .when(magazzino).scarica(anyString(), anyInt());

        assertThatThrownBy(() -> servizio.esegui(richiestaDiProva()))
            .isInstanceOf(StockInsufficienteException.class);

        // Query diretta sul database: il rollback c'è stato davvero
        long ordini = jdbc.sql("select count(*) from ordini").query(Long.class).single();
        assertThat(ordini).isZero();
    }

    @AfterEach
    void pulisci() {                              // nessun rollback automatico: si ripulisce a mano
        jdbc.sql("delete from ordini").update();
    }
}
```
- Un test annotato `@Transactional` gira dentro una transazione che Spring annulla a fine test: il servizio si **unisce** a essa (`REQUIRED`), quindi commit e rollback veri non avvengono mai durante il test
- Cosa non si vede: il rollback del servizio (arriva solo a fine test), gli errori che emergono al commit (vincoli, `@Version`), le scritture non ancora inviate al database (*flush*), i caricamenti lazy che in produzione darebbero errore
- Un `REQUIRES_NEW` invece fa un commit vero e il suo dato **resta** nel database dopo il test
- Per testare il comportamento transazionale: niente `@Transactional` sul test, verifica con una query diretta, pulizia a mano
- Nei test dei repository (`@DataJpaTest`) la transazione automatica è invece comoda: ogni test parte da un database pulito
- Meglio un PostgreSQL vero (Testcontainers) di un database in memoria: isolamento e vincoli si comportano come in produzione

### Intermedio
Cosa mostra: `REQUIRES_NEW`, `rollbackFor` e `readOnly` in un servizio che registra anche i tentativi falliti.

```java
@Service
class RegistroTentativi {
    // Transazione INDIPENDENTE: il suo commit non dipende da quello del chiamante
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registra(String sku, String esito) {
        tentativi.save(new Tentativo(sku, esito));
    }
}

@Service
class CreaOrdineService {
    // rollbackFor: di default le eccezioni CONTROLLATE farebbero commit
    @Transactional(rollbackFor = Exception.class)
    public OrdineId esegui(RichiestaOrdine richiesta) throws PagamentoRifiutatoException {
        try {
            ordini.salva(Ordine.crea(richiesta));
            pagamenti.addebita(richiesta);        // può lanciare PagamentoRifiutatoException (controllata)
            return richiesta.id();
        } catch (PagamentoRifiutatoException e) {
            registro.registra(richiesta.id().valore(), "RIFIUTATO");   // resta salvato anche col rollback
            throw e;                                                   // rilancia: l'ordine viene annullato
        }
    }

    @Transactional(readOnly = true)               // solo lettura: niente dirty checking
    public List<OrdineDto> ultimi(ClienteId cliente) {
        return ordini.ultimiDi(cliente);
    }
}
```
- Il rollback dell'ordine non cancella la riga di `RegistroTentativi`: ha una transazione sua
- `rollbackFor = Exception.class` allinea le eccezioni controllate a quelle non controllate
- Il `try/catch` rilancia l'eccezione: se la inghiottisse, Spring farebbe commit
- `REQUIRES_NEW` lavora solo se il metodo è chiamato attraverso il proxy, quindi dal servizio vicino e non con `this`

#### Come vedere se una transazione è attiva
Cosa mostra: due strumenti per controllare se il proxy ha aperto la transazione, utili per l'esercizio Medio.

```java
@Transactional
public OrdineId esegui(RichiestaOrdine richiesta) {
    // true se il metodo gira davvero in una transazione; false = proxy saltato
    log.info("attiva? {}", TransactionSynchronizationManager.isActualTransactionActive());
    // nome della transazione corrente: "classe.metodo" di chi l'ha aperta
    log.info("nome: {}", TransactionSynchronizationManager.getCurrentTransactionName());
    // ...
}
```
```properties
# Nei log compaiono apertura, partecipazione, commit e rollback di ogni transazione
logging.level.org.springframework.transaction=TRACE
```
- `isActualTransactionActive()` vale `false` quando il proxy è stato saltato (self-invocation, metodo `private`, oggetto creato con `new`): è la prova più rapida in un test
- `getCurrentTransactionName()` mostra **chi** ha aperto la transazione: in un metodo `REQUIRED` annidato resta il nome del metodo esterno, in un `REQUIRES_NEW` cambia
- Nei log, per ogni chiamata attraverso il proxy compaiono righe del tipo "Creating new transaction" o "Participating in existing transaction"; se per una chiamata non compare nulla, il proxy non è intervenuto
- Sono strumenti per capire e per i test: non vanno lasciati nel codice di produzione

### Avanzato
Cosa mostra: il lock ottimistico con `@Version` e un retry in cui ogni tentativo apre una nuova transazione.

```java
@Entity
class ArticoloEntity {
    @Id String sku;
    int giacenza;

    @Version long versione;                       // Hibernate: UPDATE ... WHERE sku = ? AND versione = ?

    void scarica(int quantita) {
        if (giacenza < quantita) throw new StockInsufficienteException(sku);
        giacenza -= quantita;
    }
}

@Service
class ScaricoService {
    @Transactional
    public void scarica(String sku, int quantita) {
        var articolo = articoli.findById(sku).orElseThrow();
        articolo.scarica(quantita);               // nessun save(): il dirty checking scrive al commit
    }   // se un'altra transazione ha già modificato la riga: ObjectOptimisticLockingFailureException
}

@Service
class ScaricoConRetry {
    private final ScaricoService scarico;
    ScaricoConRetry(ScaricoService scarico) { this.scarico = scarico; }

    // Fuori dalla transazione: ogni tentativo apre una transazione NUOVA e rilegge la riga aggiornata
    @Retryable(includes = ObjectOptimisticLockingFailureException.class, maxRetries = 3, delay = 50)
    public void scarica(String sku, int quantita) {
        scarico.scarica(sku, quantita);
    }
}
```
- `@Version` fa fallire il secondo scrittore invece di cancellare in silenzio la modifica del primo
- Il conflitto si manifesta al commit, cioè all'uscita del metodo transazionale
- Il retry sta in un altro bean: se stesse dentro la stessa transazione, ripeterebbe il tentativo con gli stessi dati vecchi
- Dopo l'ultimo tentativo l'eccezione arriva al chiamante, che può avvisare l'utente

#### Il retry sta attorno all'intero caso d'uso
Cosa mostra: come combinare il caso d'uso del Base con il retry, perché il conflitto di `@Version` compare al commit dell'intera transazione.

```java
@Service
class CreaOrdineConRetry {
    private final CreaOrdineService servizio;     // contiene @Transactional (esempio Base)

    CreaOrdineConRetry(CreaOrdineService servizio) { this.servizio = servizio; }

    // Richiede @EnableResilientMethods (MG4). Sta fuori dalla transazione, al confine più esterno
    @Retryable(includes = ObjectOptimisticLockingFailureException.class, maxRetries = 3, delay = 50)
    public OrdineId esegui(RichiestaOrdine richiesta) {
        return servizio.esegui(richiesta);        // ogni tentativo: transazione nuova, ordine rifatto da capo
    }
}
```
- Nel Base `scarica()` si unisce alla transazione dell'ordine: il conflitto di `@Version` esce al commit di `esegui`, non dentro `scarica`
- Un retry attorno al solo scarico non vedrebbe mai l'eccezione: deve stare attorno all'intero metodo transazionale
- Regola: il retry sta al **confine più esterno** del caso d'uso, mai dentro la transazione che deve rifare
- `maxRetries = 3` sono i tentativi *dopo* il primo: al massimo 4 in totale
- Rifare il caso d'uso significa rifare tutto: deve essere ripetibile (il rollback ha annullato il tentativo precedente) e non avere effetti esterni irreversibili (e-mail, chiamate HTTP) dentro la transazione
- `includes` limita il retry al conflitto: `StockInsufficienteException` non viene ripetuta, perché riprovare non cambierebbe l'esito

#### Dal listener al registro eventi (Spring Modulith)
Cosa mostra: cosa serve per attivare il registro degli eventi, lasciando invariato il listener di MG4.

```xml
<!-- la versione viene dal BOM di Spring Modulith (MG3) -->
<dependency>
    <groupId>org.springframework.modulith</groupId>
    <artifactId>spring-modulith-starter-jpa</artifactId>
</dependency>
```
```properties
# Ripubblica all'avvio gli eventi non completati
spring.modulith.events.republish-outstanding-events-on-restart=true
# Cosa fare degli eventi completati: update (default, restano), delete o archive
spring.modulith.events.completion-mode=archive
```
```java
// modulo magazzino: il listener NON cambia rispetto a MG4
@Component
class ScaricoSuOrdineConfermato {
    @TransactionalEventListener                   // dopo il commit
    @Transactional(propagation = Propagation.REQUIRES_NEW)   // per scrivere serve una transazione nuova
    void su(OrdineConfermato evento) {
        gestione.applica(evento);
    }
}
```
- Il registro scrive una riga nella tabella `event_publication` **nella stessa transazione** dell'ordine: o si salvano entrambi o nessuno dei due
- Se il listener termina bene, la riga viene marcata come completata; se fallisce o l'applicazione si ferma, resta **incompleta** e l'evento non va perso
- Gli eventi incompleti si ripubblicano all'avvio con la proprietà sopra, oppure a mano con `IncompleteEventPublications`
- La consegna è *almeno una volta*: dopo una ripubblicazione il listener può ricevere lo stesso evento due volte, quindi deve essere **idempotente**
- La tabella si crea con `spring.jpa.hibernate.ddl-auto` in sviluppo e con uno script di migrazione in produzione
- Gli eventi completati restano nella tabella per default: con `delete` o `archive` non crescono all'infinito
- `@ApplicationModuleListener` è la scorciatoia che combina asincronia, transazione nuova e ascolto dopo il commit
- È il primo passo verso il transactional outbox (MG9): lo stesso principio, applicato all'invio verso l'esterno

## Esercizi

### Facile
Obiettivo: in un'applicazione "Conto corrente" scrivere un bonifico che addebita un conto e accredita l'altro in un unico metodo `@Transactional`. Scrivere un test in cui l'accredito fallisce con un'eccezione e verificare che anche l'addebito risulti annullato.

### Medio
Obiettivo: il servizio di "Prenotazione sale" contiene tre difetti di transazione: un metodo `@Transactional` chiamato con `this` da un altro metodo della stessa classe, un'eccezione controllata che non provoca rollback e un'annotazione su un metodo `private`. Trovare i tre difetti con tre test che falliscono e correggerli uno per uno, spiegando per ciascuno la causa.

### Difficile
Obiettivo: in una "Biglietteria concerti" due acquirenti comprano l'ultimo biglietto nello stesso istante. Riprodurre il conflitto con due thread, aggiungere un campo `@Version` e dimostrare che solo un acquisto riesce; poi gestire l'altro con un retry (ogni tentativo in una transazione nuova) fino a un limite, con un messaggio chiaro quando i biglietti sono finiti.

## Dove si usa in ShopFlow

Percorsi relativi a `MG2_lun-2026-11-23_Spring-Boot-3.5-a-4.1.2/shopflow-boot35/src/main/java/com/shopflow/`

**Transazioni dichiarative (`@Transactional`)**
- `ordini/interno/CreaOrdineService.java:38`: `@Transactional(rollbackFor = Exception.class)` sul caso d'uso `esegui`, che crea l'ordine, scarica il magazzino e addebita il pagamento nella stessa transazione (esempi *Base* e *Intermedio*)
- `ordini/interno/CreaOrdineService.java:59`: il metodo `eseguiDaDentro` chiama `this.esegui(...)`: la self-invocation salta il proxy, quindi niente transazione (esempio *Come vedere se una transazione è attiva*)
- `magazzino/interno/ScaricoService.java:18`: `@Transactional` sul metodo `scarica`, che si unisce alla transazione dell'ordine (propagazione REQUIRED)
- `ordini/interno/OrdineJpaAdapter.java:28`: `@Transactional` sul metodo `salva`, che si unisce alla transazione del caso d'uso
- `ordini/interno/OrdineQueryService.java:23` e `:28`: `@Transactional(readOnly = true)` sui metodi di lettura (esempio *Intermedio*: `readOnly` per le consultazioni)

**Propagazione `REQUIRES_NEW`**
- `ordini/interno/RegistroTentativi.java:25`: `@Transactional(propagation = Propagation.REQUIRES_NEW)` sul metodo `registra`, che scrive il tentativo rifiutato in una transazione indipendente, così resta anche quando l'ordine fa rollback
- `magazzino/interno/PreparaSpedizione.java:31`: `@Transactional(propagation = Propagation.REQUIRES_NEW)` sul listener, che scrive in una transazione nuova dopo il commit dell'ordine

**Lock ottimistico (`@Version`)**
- `magazzino/interno/ArticoloEntity.java:19`: campo `@Version` sull'articolo; il metodo `scarica` (riga 30) modifica la giacenza senza chiamare `save()`, e il conflitto esce al commit

**Retry al confine esterno del caso d'uso**
- `ordini/interno/CreaOrdineConRetry.java:26`: `@Retryable(includes = ObjectOptimisticLockingFailureException.class, maxRetries = 3, delay = 50)` sul metodo `esegui`, fuori dalla transazione, che chiama `CreaOrdineService` attraverso il proxy (esempio *Avanzato*)

**Eventi pubblicati nella transazione e ascoltati dopo il commit**
- `ordini/interno/CreaOrdineService.java:54`: `eventi.publishEvent(new OrdineConfermato(...))`, pubblicato dentro la transazione e salvato nel registro di Spring Modulith (`event_publication`)
- `magazzino/interno/PreparaSpedizione.java:30-31`: `@TransactionalEventListener` con `@Transactional(propagation = Propagation.REQUIRES_NEW)` sul metodo `su`, che parte solo dopo il commit

**Test sul comportamento transazionale**
- `src/test/java/com/shopflow/ordini/interno/CreaOrdineServiceTest.java:34`: `ordineNonSalvatoSeScaricoFallisce`, che verifica con una query diretta che il rollback c'è stato (niente `@Transactional` sulla classe di test)
- `src/test/java/com/shopflow/ordini/interno/CreaOrdineServiceTest.java:46`: `pagamentoRifiutatoAnnullaOrdineMaIlTentativoResta`, che verifica il rollback su eccezione controllata e la persistenza del tentativo in `REQUIRES_NEW`
- `src/test/java/com/shopflow/FlussoOrdineTest.java:34`: `ordineCreatoScaricaLoStockEPreparaLaSpedizione`, che verifica l'evento dopo il commit e il registro `event_publication`
- `src/test/java/com/shopflow/FlussoOrdineTest.java:61`: `stockInsufficienteDa409ENonLasciaTracce`, che verifica il rollback completo di un ordine con stock insufficiente
