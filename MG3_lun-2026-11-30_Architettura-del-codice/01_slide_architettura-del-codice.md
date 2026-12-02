# Architettura del codice: livelli, esagonale e monolite modulare

## Spiegazione teorica

**Perché ragionare sull'architettura del codice**
- L'architettura decide *chi può dipendere da chi*: con confini chiari il codice resta modificabile, con confini sfumati ogni modifica rompe qualcosa altrove
- Si parte da un'applicazione unica ben organizzata: scomporla in microservizi dopo è molto più semplice

**Tre modi di organizzare il codice**
- **A livelli**: controller → servizio → repository; ogni livello usa solo quello sotto. Semplice, ma il database tende a diventare il centro e i servizi si riducono a passare dati
- **Esagonale (porte e adattatori)**: il dominio sta al centro e non conosce Spring, JPA o REST. Le **porte** sono interfacce (in ingresso: i casi d'uso; in uscita: ciò che serve al dominio, come un repository). Gli **adattatori** (controller REST, JPA, client HTTP) implementano o usano le porte. Le dipendenze puntano sempre verso il dominio
- **Monolite modulare**: un'unica applicazione divisa in moduli per area funzionale (`ordini`, `magazzino`, `pagamenti`). Ogni modulo espone una piccola API e nasconde il resto; i moduli si parlano tramite l'API o con eventi

**Concetti tattici di DDD (Domain-Driven Design)**
- **Entità**: oggetto con identità che resta nel tempo (un ordine)
- **Value object**: oggetto definito dai suoi valori, immutabile (un importo, come il `Denaro` di MG1)
- **Aggregato**: gruppo di oggetti trattato come un'unità, con una **radice** che garantisce le regole (invarianti); si modifica solo passando dalla radice
- **Repository**: porta per salvare e leggere gli aggregati, uno per aggregato
- **Servizio di dominio**: logica che non appartiene a una sola entità

### Come si combinano in ShopFlow

Questa sezione unisce i tre concetti: monolite modulare, esagonale e DDD. ShopFlow li usa insieme nel modulo `ordini`.


Esempio: il caso d'uso "crea ordine". Il percorso parte dalla richiesta HTTP e arriva fino al database.

```
ordini/interno/OrdineController      ← adattatore in ingresso: riceve HTTP POST /ordini
  └─ ordini/CreaOrdine               ← porta in ingresso (interfaccia pubblica del modulo)
      └─ ordini/interno/CreaOrdineConRetry   ← decorator: riprova in caso di conflitto
          └─ ordini/interno/CreaOrdineService ← caso d'uso: orchestra le chiamate
              ├─ ordini/dominio/Ordine           ← dominio: regole, nessun framework
              ├─ ordini/dominio/OrdineRepository ← porta in uscita (interfaccia)
              │    └─ ordini/interno/OrdineJpaAdapter  ← adattatore in uscita: usa JPA
              ├─ ordini/spi/ScaricoMagazzino     ← porta verso magazzino (interfaccia nominata)
              │    └─ magazzino/interno/ScaricoService ← implementazione nel modulo magazzino
              └─ ApplicationEventPublisher       ← pubblica OrdineConfermato (evento)
```

Dove sta ogni cosa, nel progetto:

```
shopflow/src/main/java/com/shopflow/
├─ ShopFlowApplication.java    ← classe principale: ogni sotto-package diretto è un modulo
├─ comune/                     ← modulo OPEN: Denaro, Result, audit
├─ ordini/                     ← modulo ordini
│   ├─ CreaOrdine.java         ← API pubblica (porta in ingresso)
│   ├─ OrdineId.java, RichiestaOrdine.java, OrdineConfermato.java  ← API: tipi usati nelle firme
│   ├─ spi/                    ← API aperta solo ai moduli autorizzati (ScaricoMagazzino)
│   ├─ dominio/                ← INTERNO: Ordine, RigaOrdine, OrdineRepository
│   └─ interno/                ← INTERNO: servizi, controller, adattatori JPA
├─ magazzino/                  ← modulo magazzino (dipende da ordini e ordini::spi)
└─ pagamenti/                  ← modulo pagamenti (Pagamenti.java + implementazione in interno/)
```

#### Parole chiave e cosa indicano

| Parola chiave | Dove la trovi | Cosa significa |
|---|---|---|
| `package` con nome modulo | `ordini/`, `magazzino/` | Ogni sotto-package diretto di `ShopFlowApplication` è un modulo |
| `interno` / `dominio` | `ordini/interno/`, `ordini/dominio/` | Convenzione: i tipi qui non si usano dagli altri moduli. La regola è verificata da `verify()` |
| `@ApplicationModule` | `magazzino/package-info.java`, `comune/package-info.java` | Descrive il modulo: tipo (`OPEN` per `comune`) e dipendenze consentite (`allowedDependencies`) |
| `allowedDependencies` | `magazzino/package-info.java` | Elenco delle dipendenze permesse: qualsiasi altra dipendenza fa fallire `verify()` |
| `@NamedInterface("spi")` | `ordini/spi/package-info.java` | Apre un solo sotto-package del modulo agli altri moduli, senza esporre `dominio` o `interno` |
| `ordini::spi` | `magazzino/package-info.java` | Riferimento all'interfaccia nominata `spi` del modulo `ordini` |
| `verify()` | `ArchitetturaTest.java` | Controlla cicli tra moduli, accessi a package interni e dipendenze non dichiarate |
| ArchUnit (`noClasses()...`) | `ArchitetturaTest.dominioSenzaFramework` | Regola scritta come test: il package `dominio` non può dipendere da Spring o JPA |
| Porta in ingresso | `ordini/CreaOrdine.java` | Interfaccia che il mondo esterno può chiamare (il caso d'uso) |
| Porta in uscita | `ordini/dominio/OrdineRepository.java`, `ordini/spi/ScaricoMagazzino.java` | Interfaccia che il dominio chiede all'esterno, con i termini del dominio |
| Adattatore | `OrdineJpaAdapter`, `OrdineController`, `ScaricoService` | Classe che implementa una porta o la usa, traducendo verso la tecnologia (JPA, HTTP, altro modulo) |
| `implements` | `OrdineJpaAdapter implements OrdineRepository` | Adattatore che realizza una porta |
| `@Service` / `@Repository` / `@RestController` | `CreaOrdineService`, `OrdineJpaAdapter`, `OrdineController` | Annotazioni Spring che registrano la classe come bean e ne dichiarano il ruolo |
| `@Primary` | `CreaOrdineConRetry` | Quando ci sono più implementazioni della stessa porta, questa è quella scelta per l'iniezione |
| `@Transactional` | `CreaOrdineService.esegui`, `OrdineJpaAdapter.salva` | Il metodo gira in una transazione; l'annotazione agisce tramite un proxy |
| `@Retryable` | `CreaOrdineConRetry.esegui`, `MagazzinoGateway.giacenza` | Decorator: riprova il metodo in caso di eccezione indicata |
| `@ConcurrencyLimit` | `MagazzinoGateway.riserva` | Decorator: limita il numero di chiamate contemporanee al metodo |
| `@Audited` / `@Aspect` | `CreaOrdineService.esegui`, `comune/audit/AuditAspect.java` | Annotazione letta da un aspect che registra l'azione dopo l'esecuzione |
| `ApplicationEventPublisher` / `OrdineConfermato` | `CreaOrdineService`, `ordini/OrdineConfermato.java` | Pubblica un evento che il modulo non conosce chi ascolterà |
| `@TransactionalEventListener` | `magazzino/interno/PreparaSpedizione.java` | Ascoltatore dell'evento: parte solo dopo il commit della transazione |
| `Result` | `comune/Result.java` | Valore che è `Ok` o `Errore`: gli errori non passano come eccezioni fino al dominio |

**Controllare i confini con strumenti automatici**
- **Spring Modulith**: `ApplicationModules.verify()` fallisce se ci sono cicli tra moduli, accessi a classi interne di un altro modulo o dipendenze non consentite; genera anche la documentazione dei moduli
- **ArchUnit**: scrive regole sul codice come test (es. "il dominio non dipende da Spring"); dalla versione 1.4.1 legge il bytecode di Java 25

**Pattern GoF già presenti in Spring**
- **Strategy**: `PasswordEncoder` (BCrypt, Argon2…) è intercambiabile
- **Template Method**: `JdbcTemplate` e `TransactionTemplate` fissano la sequenza, tu fornisci il passo variabile
- **Factory**: `BeanFactory` e `FactoryBean` creano gli oggetti al posto del codice
- **Proxy**: `@Transactional` e `@Cacheable` avvolgono il bean in un proxy (MG4)
- **Decorator**: `@Retryable` e `@ConcurrencyLimit` aggiungono comportamento attorno a un metodo (MG4, MG6)
- **Observer**: `ApplicationEventPublisher` e `@EventListener` (MG4)
- **Chain of Responsibility**: la filter chain di Spring Security (MG8)

## Esempi teorici di utilizzo

- **Cambiare il database senza toccare il dominio**: con porte e adattatori si passa da PostgreSQL a un altro archivio riscrivendo solo l'adattatore, non le regole degli ordini
- **Testare le regole di business senza avviare Spring**: se il dominio non dipende dal framework, un test lo esegue in millisecondi con semplici oggetti Java
- **Evitare che un modulo "peschi" dal database di un altro**: il modulo `pagamenti` che legge direttamente le tabelle di `ordini` rende impossibile cambiarle senza rompere i pagamenti
- **Preparare la scomposizione in microservizi**: un modulo con API chiara e senza accessi interni si estrae in un servizio separato cambiando solo l'adattatore, non riscrivendo il codice
- **Impedire che l'architettura peggiori col tempo**: un test che fallisce quando qualcuno aggiunge una dipendenza vietata ferma il problema nella build, non in una revisione manuale
- **Un aggregato che protegge le regole**: un ordine non può avere righe con quantità negativa perché è la radice a rifiutarle, e nessun altro codice modifica le righe direttamente
- **Riconoscere i pattern nel framework**: sapere che `@Transactional` è un proxy o che il filtro di sicurezza è una catena rende più chiaro perché certe cose funzionano e altre no

## Esempi di codice

### Base
Cosa mostra: la struttura a moduli di ShopFlow e un test Spring Modulith che ne verifica i confini.

```
com.shopflow
 ├─ ShopFlowApplication.java      ← classe principale: ogni sotto-package diretto è un modulo
 ├─ ordini/                       ← modulo "ordini"
 │   ├─ CreaOrdine.java           ← API: porta in ingresso (pubblica)
 │   ├─ OrdineId.java             ← API: tipi che compaiono nelle firme dell'API
 │   ├─ RichiestaOrdine.java
 │   ├─ OrdineConfermato.java     ← API: evento pubblicato dal modulo
 │   ├─ spi/                      ← interfaccia nominata, aperta solo ai moduli autorizzati (Avanzato)
 │   ├─ dominio/                  ← Ordine, RigaOrdine, OrdineRepository (porta in uscita): INTERNO
 │   └─ interno/                  ← CreaOrdineService, OrdineJpaAdapter, OrdineController, OrdineEntity: INTERNO
 ├─ magazzino/                    ← stessa struttura
 └─ pagamenti/                    ← stessa struttura
```

```xml
<!-- pom.xml: Spring Modulith non è gestito da Boot, si importa il suo BOM -->
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.springframework.modulith</groupId>
      <artifactId>spring-modulith-bom</artifactId>
      <version>2.1.0</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
<!-- poi: spring-modulith-starter-core e, con scope test, spring-modulith-starter-test -->
```

```java
class ArchitetturaTest {

    // Analizza il codice e ricava i moduli dai sotto-package della classe principale
    ApplicationModules moduli = ApplicationModules.of(ShopFlowApplication.class);

    @Test
    void confiniRispettati() {
        moduli.verify();    // fallisce se: cicli tra moduli, accesso a "interno", dipendenze non consentite
    }
}
```
- Per default ogni sotto-package diretto della classe principale è un modulo
- Solo i tipi nel package del modulo sono la sua API; i sotto-package (come `dominio` e `interno`) sono nascosti agli altri moduli
- I tipi che compaiono nelle firme dell'API (come `OrdineId`) devono stare nel package radice: se stessero in un sotto-package, gli altri moduli non potrebbero usarli
- Java non può impedire l'accesso a una classe pubblica di un altro package: lo fa il test
- Il test gira nella build di ogni giorno, quindi una violazione si vede subito

**Un ciclo tra moduli fa fallire `verify()`**
```java
// PRIMA: ciclo, ordini → magazzino e magazzino → ordini
// ordini/interno/CreaOrdineService.java
magazzino.riserva(ordine);                  // usa l'API di magazzino
// magazzino/interno/RiservaService.java
ordini.trova(id);                           // usa l'API di ordini ⇒ ciclo, verify() fallisce

// DOPO: una sola direzione, magazzino → ordini
// ordini/interno/CreaOrdineService.java
eventi.publishEvent(new OrdineConfermato(ordine.id()));    // ordini non conosce magazzino
// magazzino/interno/RiservaStock.java
@EventListener
void su(OrdineConfermato evento) { /* riserva lo stock */ } // dipende da ordini solo per il tipo dell'evento
```
- Le dipendenze tra moduli devono formare un grafo senza cicli
- Per far andare le informazioni anche nell'altro verso si pubblica un evento: chi lo pubblica non conosce chi lo ascolta
- L'evento fa parte dell'API del modulo che lo pubblica (`ordini`)
- Eventi e transazioni si approfondiscono in MG4 e MG5

**Cosa compare quando `verify()` rileva una violazione**
```
org.springframework.modulith.core.Violations:
- Module 'pagamenti' depends on non-exposed type com.shopflow.ordini.interno.OrdineEntity
  within module 'ordini'!
```
Per un ciclo, il messaggio elenca i moduli coinvolti, in una forma simile a `Cycle detected: Slice ordini -> Slice magazzino -> Slice ordini` (il testo esatto può variare tra le versioni).
- Ogni riga indica il modulo che sbaglia, il tipo usato e il modulo a cui appartiene
- Correzione: usare l'API del modulo, aprire un'interfaccia nominata oppure sostituire la chiamata con un evento
- Dopo la correzione si rilancia il test: deve tornare verde

### Intermedio
Cosa mostra: il modulo `ordini` in stile esagonale, con porte in ingresso e in uscita e due adattatori.

```java
// ---- Dominio e applicazione: nessun import di Spring Data, JPA o REST ----

// PORTA in ingresso (package ordini, API): il caso d'uso che il mondo esterno può chiamare
public interface CreaOrdine {
    OrdineId esegui(RichiestaOrdine richiesta);
}

// PORTA in uscita (package ordini.dominio): ciò che il dominio chiede all'esterno, con i suoi termini
public interface OrdineRepository {
    Optional<Ordine> trova(OrdineId id);
    void salva(Ordine ordine);
}

@Service
class CreaOrdineService implements CreaOrdine {          // package ordini.interno
    private final OrdineRepository ordini;                   // dipende dalla porta, non da JPA

    CreaOrdineService(OrdineRepository ordini) { this.ordini = ordini; }

    public OrdineId esegui(RichiestaOrdine richiesta) {
        var ordine = Ordine.crea(richiesta);                 // regole nel dominio
        ordini.salva(ordine);
        return ordine.id();
    }
}

// ---- Adattatori: conoscono la tecnologia e dipendono dalle porte ----

// Adattatore in uscita (package ordini.interno): implementa la porta con Spring Data JPA
@Repository
class OrdineJpaAdapter implements OrdineRepository {
    private final OrdineJpaRepository jpa;                   // interfaccia Spring Data
    OrdineJpaAdapter(OrdineJpaRepository jpa) { this.jpa = jpa; }

    public Optional<Ordine> trova(OrdineId id) { return jpa.findById(id.valore()).map(OrdineEntity::inDominio); }
    public void salva(Ordine ordine)           { jpa.save(OrdineEntity.da(ordine)); }
}

// Adattatore in ingresso (package ordini.interno): traduce HTTP in una chiamata alla porta
@RestController
class OrdineController {
    private final CreaOrdine creaOrdine;                     // dipende dalla porta
    OrdineController(CreaOrdine creaOrdine) { this.creaOrdine = creaOrdine; }

    @PostMapping("/ordini")
    OrdineId crea(@RequestBody RichiestaOrdine richiesta) { return creaOrdine.esegui(richiesta); }
}
```
- Le dipendenze puntano verso il dominio: gli adattatori conoscono le porte, mai il contrario
- `OrdineEntity` (JPA) e `Ordine` (dominio) sono due classi separate: il database non detta il modello
- Per cambiare database o aggiungere un secondo ingresso (messaggi, test) si scrive un nuovo adattatore
- Il prezzo è un po' di codice in più: ha senso dove la logica di dominio conta, meno in un semplice CRUD

**L'aggregato `Ordine`: la radice custodisce le regole**
```java
// package ordini.dominio: radice dell'aggregato Ordine
public class Ordine {
    private final OrdineId id;
    private final List<RigaOrdine> righe = new ArrayList<>();   // oggetti interni all'aggregato

    private Ordine(OrdineId id) { this.id = id; }

    // Unico modo di creare un ordine: le regole passano sempre da aggiungiRiga
    public static Ordine crea(RichiestaOrdine richiesta) {
        var ordine = new Ordine(OrdineId.nuovo());
        richiesta.righe().forEach(r -> ordine.aggiungiRiga(r.sku(), r.quantita(), r.prezzo()));
        return ordine;
    }

    public void aggiungiRiga(String sku, int quantita, Denaro prezzo) {
        if (quantita <= 0)                                      // invariante protetta dalla radice
            throw new IllegalArgumentException("la quantità deve essere positiva");
        righe.add(new RigaOrdine(sku, quantita, prezzo));
    }

    public List<RigaOrdine> righe() { return List.copyOf(righe); }   // copia non modificabile
    public OrdineId id() { return id; }
}
```
- Le righe si modificano solo tramite la radice: nessun altro codice può violare le regole
- Il repository salva e legge l'aggregato intero (`OrdineRepository` lavora con `Ordine`, non con le righe)
- Una transazione modifica un solo aggregato
- Gli altri aggregati si richiamano per identificativo (`ClienteId`), non per riferimento all'oggetto

### Avanzato
Cosa mostra: dipendenze consentite tra moduli con un'interfaccia nominata, e una regola ArchUnit sul dominio.

```java
// ordini/spi/package-info.java: espone UN sotto-package come parte dell'API del modulo
@NamedInterface("spi")
package com.shopflow.ordini.spi;

import org.springframework.modulith.NamedInterface;
```

```java
// magazzino/package-info.java: può dipendere SOLO dalla parte "spi" di ordini
@ApplicationModule(allowedDependencies = "ordini::spi")
package com.shopflow.magazzino;

import org.springframework.modulith.ApplicationModule;
```

```java
// Regola ArchUnit: il dominio degli ordini non dipende da framework né da database
class RegoleArchitettura {

    private final JavaClasses classi = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())    // solo codice di produzione
            .importPackages("com.shopflow");

    @Test
    void dominioSenzaFramework() {
        noClasses().that().resideInAPackage("..ordini.dominio..")
            .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..")
            .because("il dominio deve restare testabile senza framework")
            .check(classi);                                            // lancia AssertionError se violata
    }
}
```
- `allowedDependencies` rende esplicito chi può usare chi: una dipendenza non dichiarata fa fallire `verify()`
- `@NamedInterface` apre al di fuori del modulo solo il sotto-package che serve, senza rendere pubblico tutto il resto
- Modulith controlla i confini tra moduli; ArchUnit controlla le regole dentro un modulo: si usano insieme
- Con Java 25 serve ArchUnit 1.4.1 o successivo

## Parole chiave di ArchUnit

Una regola ArchUnit si legge come una frase: *"nessuna classe che [filtro] deve [condizione]"*. Qui le parole più importanti e più usate; tutte le altre sono nella [documentazione ufficiale di ArchUnit](https://www.archunit.org/userguide/html/000_Index.html) e nella [Javadoc](https://javadoc.io/doc/com.tngtech.archunit/archunit/latest/index.html).

| Parola chiave | Esempio | Cosa significa |
|---|---|---|
| `noClasses()` / `classes()` | `noClasses().that()...` | Apre la regola: `noClasses()` vieta qualcosa, `classes()` impone qualcosa |
| `that()` | `noClasses().that().resideInAPackage("..dominio..")` | Filtro: sceglie a quali classi si applica la regola |
| `should()` | `....should().dependOnClassesThat()...` | Condizione che le classi filtrate devono rispettare (con `noClasses()` la negazione è già nel nome) |
| `resideInAPackage` / `resideInAnyPackage` | `resideInAnyPackage("org.springframework..", "jakarta.persistence..")` | Filtro per package; `..` indica qualsiasi profondità, `resideInAnyPackage` accetta più package |
| `dependOnClassesThat()` | `.should().dependOnClassesThat().resideInAPackage("org.springframework..")` | Vero se la classe usa (campi, parametri, chiamate, `extends`, `implements`) una classe che corrisponde |
| `onlyDependOnClassesThat()` | `.should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..dominio..")` | Lista bianca: la classe può dipendere solo da ciò che è indicato |
| `haveSimpleNameEndingWith` | `classes().that().haveSimpleNameEndingWith("Controller")` | Filtro sul nome semplice della classe |
| `areAnnotatedWith` / `beAnnotatedWith` | `classes().that().areAnnotatedWith(RestController.class)` | Filtro per annotazione (`areAnnotatedWith`) o condizione sull'annotazione (`beAnnotatedWith`) |
| `because("...")` | `.because("il dominio deve restare testabile")` | Spiega perché la regola esiste: il testo compare nel messaggio di errore |
| `check(classi)` | `.check(classi)` | Esegue la regola sulle classi importate; se è violata lancia `AssertionError` |
| `ClassFileImporter` / `ImportOption` | `new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages("com.shopflow")` | Legge il bytecode dei package indicati; `DoNotIncludeTests` esclude il codice di test |
| `layeredArchitecture()` | `layeredArchitecture().layer("Servizio").definedBy("..servizio..")` | Regole tra livelli: `whereLayer("Servizio").mayOnlyBeAccessedByLayers("Controller")` |
| `slices()` / `beFreeOfCycles()` | `slices().matching("com.shopflow.(*)..").should().beFreeOfCycles()` | Gruppi di classi (per esempio i moduli) che non devono dipendere l'uno dall'altro in cerchio |
| `allowEmptyShould(true)` | `regola.allowEmptyShould(true)` | Di default la regola fallisce se il filtro non trova classi (evita falsi verdi); questa opzione lo disattiva |

## Esercizi

### Facile
Obiettivo: data una piccola applicazione "Noleggio biciclette" a livelli (`controller`, `service`, `repository`), trovare le violazioni della regola "ogni livello usa solo quello sotto" (per esempio un repository che chiama un servizio, o un controller che usa direttamente un repository) e spostare il codice in modo che le dipendenze vadano solo verso il basso.

### Medio
Obiettivo: in un'applicazione "Prenotazioni palestra" divisa nei moduli `corsi` e `abbonamenti`, il modulo `corsi` usa una classe interna di `abbonamenti`. Aggiungere un test Spring Modulith che fallisca per questo motivo, poi correggere il problema esponendo un'API nel package del modulo oppure un'interfaccia nominata, e verificare che il test torni verde.

### Difficile
Obiettivo: in un'applicazione "Biglietteria cinema", un servizio di prenotazione usa direttamente un repository Spring Data e le sue entità JPA. Introdurre una porta in uscita e un adattatore JPA, in modo che il servizio e il dominio non importino più nulla da `jakarta.persistence` né da Spring Data. Scrivere una regola ArchUnit che fallisca se qualcuno reintroduce la dipendenza e verificare che prima della modifica la regola fallisce.

### Progetto: da zero, una sola entità
Obiettivo: creare un mini progetto Spring Boot "Buoni regalo" (Java 25, Spring Boot 4.1.2, Maven) con una sola entità, `Buono`, applicando porte e adattatori e le regole di architettura viste nelle slide.

**Regole di business**
- Un buono si emette con un importo tra 10 e 500 euro
- Si può spendere solo un importo positivo e non superiore al saldo
- Quando il saldo arriva a zero, il buono è esaurito
- Il buono scade 12 mesi dopo l'emissione (il giorno di scadenza è ancora valido); un buono scaduto non si può usare

**Struttura da rispettare** (modulo `buoni`)
- `buoni/`: API del modulo, cioè la porta in ingresso (interfaccia) e i tipi usati nelle sue firme, come `BuonoId`
- `buoni/dominio/`: `Buono`, il value object `Importo`, la porta in uscita `BuonoRepository`
- `buoni/interno/`: servizio, controller REST, adattatore del repository (in memoria)

**Vincoli di architettura**
- Il dominio non importa nulla da Spring né da JPA
- Le regole di business stanno in `Buono` e `Importo`, non nel servizio o nel controller
- Il saldo cambia solo tramite i metodi di `Buono`: nessun setter
- Servizio e controller dipendono dalle porte, non dalle implementazioni
- `Importo` è immutabile

**API**
- `POST /buoni`: emette un buono
- `POST /buoni/{id}/spese`: spende una parte del saldo
- `GET /buoni/{id}`: mostra saldo, scadenza e stato
- Buono inesistente: 404; regola violata: 422

**Finito quando**
- Un test JUnit senza Spring verifica tutte le regole di business (la data di oggi arriva come parametro)
- Una regola ArchUnit vieta al dominio di dipendere da Spring e JPA, ed è verde
- Aggiungendo apposta al dominio una dipendenza da Spring, la regola diventa rossa
- Le tre chiamate dell'API funzionano

**Estensioni facoltative**
- Sostituire l'adattatore in memoria con uno JPA (H2), senza modificare dominio e servizio
- Aggiungere un modulo `notifiche` che ascolta l'evento `BuonoEsaurito`, e un test con `ApplicationModules.verify()`

## Dove si vede nel codice: script di ShopFlow

Percorsi relativi alla cartella `shopflow/`. Per ogni comportamento, il test indicato lo dimostra eseguendolo.

| Comportamento (slide) | Codice | Test che lo dimostra |
|---|---|---|
| Confini tra moduli controllati con `verify()` | `src/test/java/com/shopflow/ArchitetturaTest.java` | `ArchitetturaTest.confiniRispettati`, `moduliAttesi` |
| Moduli e dipendenze consentite (`allowedDependencies`) | `src/main/java/com/shopflow/magazzino/package-info.java` | `ArchitetturaTest.confiniRispettati` |
| Interfaccia nominata aperta a un solo modulo | `src/main/java/com/shopflow/ordini/spi/package-info.java`, `ordini/spi/ScaricoMagazzino.java` | `ArchitetturaTest.confiniRispettati` |
| Regola ArchUnit: il dominio non dipende da framework | `src/main/java/com/shopflow/ordini/dominio/` | `ArchitetturaTest.dominioSenzaFramework` |
| Logica di dominio testata senza Spring | `src/main/java/com/shopflow/ordini/dominio/Ordine.java` | `ordini/dominio/OrdineTest.java` |
| Porta in ingresso (caso d'uso) | `src/main/java/com/shopflow/ordini/CreaOrdine.java` | `ordini/interno/CreaOrdineServiceTest.java` |
| Porta in uscita (repository del dominio) | `src/main/java/com/shopflow/ordini/dominio/OrdineRepository.java` | `ordini/interno/CreaOrdineServiceTest.java` |
| Adattatore JPA della porta di uscita | `src/main/java/com/shopflow/ordini/interno/OrdineJpaAdapter.java` | `FlussoOrdineTest.java` |
| Adattatore HTTP della porta di ingresso | `src/main/java/com/shopflow/ordini/interno/OrdineController.java` | `ordini/interno/OrdineControllerVersioniTest.java`, `FlussoOrdineTest.java` |
| Aggregato: la radice rifiuta le regole non valide, le righe non escono modificabili | `src/main/java/com/shopflow/ordini/dominio/Ordine.java` (`aggiungiRiga`, `righe()`, transizioni di stato) | `ordini/dominio/OrdineTest.java` (`laRadiceRifiutaQuantitaNonPositive`, `leRigheNonSiModificanoDaFuori`, `transizioniDiStato`) |
| Modulo che usa la porta implementata da un altro modulo | `src/main/java/com/shopflow/magazzino/interno/ScaricoService.java` (implementa `ScaricoMagazzino`) | `FlussoOrdineTest.ordineCreatoScaricaLoStockEPreparaLaSpedizione` |
| Evento pubblicato dal modulo, ascoltato dopo il commit (Observer) | `src/main/java/com/shopflow/ordini/OrdineConfermato.java`, `ordini/interno/CreaOrdineService.java` (`publishEvent`), `magazzino/interno/PreparaSpedizione.java` (`@TransactionalEventListener`) | `FlussoOrdineTest.ordineCreatoScaricaLoStockEPreparaLaSpedizione` |
| Proxy di `@Transactional` e self-invocation che lo salta | `src/main/java/com/shopflow/ordini/interno/CreaOrdineService.java` (`esegui`, `eseguiDaDentro`) | `ordini/interno/AuditAspectTest.java`, `ordini/interno/CreaOrdineServiceTest.java` |
| Rollback su eccezione controllata, `REQUIRES_NEW` per il registro | `ordini/interno/CreaOrdineService.java`, `ordini/interno/RegistroTentativi.java` | `ordini/interno/CreaOrdineServiceTest.java` (`pagamentoRifiutatoAnnullaOrdineMaIlTentativoResta`) |
| Decorator con `@Audited` (aspect AOP) | `src/main/java/com/shopflow/comune/audit/AuditAspect.java` | `ordini/interno/AuditAspectTest.java` |
| Decorator con `@Retryable` al confine esterno del caso d'uso | `src/main/java/com/shopflow/ordini/interno/CreaOrdineConRetry.java` | non c'è un test dedicato |
| Decorator con `@Retryable` e `@ConcurrencyLimit` su un client remoto | `src/main/java/com/shopflow/ordini/client/MagazzinoGateway.java` | `ordini/client/MagazzinoGatewayTest.java` |
| Aspect che misura i tempi dei servizi | `src/main/java/com/shopflow/ordini/interno/TempiAspect.java` | non c'è un test dedicato (si vede nei log) |
| Strategy: implementazione dei pagamenti sostituibile | `src/main/java/com/shopflow/pagamenti/Pagamenti.java`, `pagamenti/interno/GestorePagamentiSimulato.java` | `CreaOrdineServiceTest.pagamentoRifiutatoAnnullaOrdineMaIlTentativoResta` |
| Errori come valore (`Result`) invece di eccezioni HTTP | `src/main/java/com/shopflow/comune/Result.java`, `ordini/client/MagazzinoGateway.java` (`riservaSicura`) | `ordini/client/MagazzinoGatewayTest.java` (`riservaSicuraTraduceGliErroriHttp`) |

Non trovati nel codice di produzione di ShopFlow: `PasswordEncoder` (Strategy), `JdbcTemplate` o `TransactionTemplate` (Template Method), `SecurityFilterChain` (Chain of Responsibility). Questi pattern restano solo come esempi nelle slide.

## Script Utili

Test verdi e direttamente collegati alla teoria. Percorsi relativi a `shopflow/src/test/java/com/shopflow/`.

| Script | Esito | Cosa dimostra |
|---|---|---|
| `ArchitetturaTest.java` | 3/3 | `verify()` sui confini tra moduli; regola ArchUnit "il dominio non dipende da framework" |
| `ordini/dominio/OrdineTest.java` | 5/5 | Regole di dominio testate senza Spring; la radice rifiuta quantità non valide; le righe non si modificano dall'esterno; transizioni di stato |
| `ordini/interno/CreaOrdineServiceTest.java` | 3/3 | Porte in uscita; rollback se lo scarico fallisce; `REQUIRES_NEW` sul registro dei tentativi |
| `ordini/interno/AuditAspectTest.java` | 2/2 | Chiamata dal proxy (l'aspect scatta) contro self-invocation (l'aspect viene saltato) |
| `FlussoOrdineTest.java` | 3/3 | Flusso completo via HTTP: ordine, scarico nella stessa transazione, evento dopo il commit |
| `ordini/client/MagazzinoGatewayTest.java` | 6/6 | `@Retryable` con il numero di tentativi, `@ConcurrencyLimit`, traduzione degli errori in `Result` |
| `ordini/interno/OrdineControllerVersioniTest.java` | 4/4 | Adattatore HTTP che traduce le richieste nella porta di ingresso |
