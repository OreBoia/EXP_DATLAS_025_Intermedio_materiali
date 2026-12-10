# Scrivere i test: `@Test` e `@MockitoBean`

## Spiegazione teorica

### `@Test`: che cos'è
- Dice a JUnit: **questo metodo è un test**, eseguilo
- Si importa da `org.junit.jupiter.api.Test` (non da `org.junit.Test`, che è JUnit 4)
- JUnit, AssertJ e Mockito arrivano tutti con `spring-boot-starter-test`
- Il metodo è `void`, di solito senza parametri, non `private` né `static`; `public` non serve
- La classe sta in `src/test/java`, nello stesso package della classe provata, e finisce per `Test`
- Il test **passa** se il metodo termina; **fallisce** se un'asserzione non è vera o esce un'eccezione

### Come si scrive un test: tre passi
1. **Arrange**: preparo i dati e le condizioni di partenza
2. **Act**: chiamo il metodo da provare, uno solo
3. **Assert**: controllo il risultato
- Il nome descrive il comportamento atteso: `caparraRifiutataAnnullaLaPrenotazione`, non `test1`
- Un test, un comportamento
- I test non dipendono l'uno dall'altro né dall'ordine di esecuzione
- Un test senza asserzioni (o `verify`) controlla solo che non escano eccezioni

### Le asserzioni più usate (AssertJ)
- `assertThat(valore).isEqualTo(atteso)`
- `assertThat(numero).isZero()`
- `assertThat(condizione).isTrue()`
- `assertThatThrownBy(() -> ...).isInstanceOf(MiaEccezione.class)`: l'operazione **deve** fallire
- Import: `import static org.assertj.core.api.Assertions.assertThat;`

### `@SpringBootTest`: quando serve Spring
- `@Test` da solo non avvia Spring: l'oggetto da provare si crea con `new`
- `@SpringBootTest` sulla classe avvia il contesto: i bean si iniettano con `@Autowired`
- Serve quando si prova qualcosa che dipende da Spring, come `@Transactional` (il proxy)
- Il database non si pulisce da solo: `@AfterEach` esegue un metodo dopo **ogni** test
- Per provare commit e rollback veri, **niente** `@Transactional` sul test

### `@MockitoBean`: un bean finto nel contesto
- **Mock**: un oggetto finto che ha gli stessi metodi di quello vero, ma fa solo ciò che gli diciamo
- `@MockitoBean` mette un mock **nel contesto Spring**, al posto del bean vero
- Chi dipende da quel bean (il servizio) riceve il mock
- Serve per le dipendenze che non vogliamo o non possiamo usare davvero: pagamenti, e-mail, servizi esterni
- Si scrive su un campo della classe di test, **senza** `@Autowired` e senza `new`:

```java
@MockitoBean Pagamenti pagamenti;
```

- Import: `org.springframework.test.context.bean.override.mockito.MockitoBean`

### Dire al mock cosa fare
- **Senza istruzioni** non fa nulla: restituisce `null`, `0`, `false` o una raccolta vuota
- Far restituire un valore: `when(mock.metodo(arg)).thenReturn(valore);`
- Far lanciare un'eccezione da un metodo con valore di ritorno: `when(mock.metodo(arg)).thenThrow(eccezione);`
- Metodo `void`: `doThrow(eccezione).when(mock).metodo(arg);`
- Controllare che sia stato chiamato: `verify(mock).metodo(arg);`
- Controllare che **non** sia stato chiamato: `verify(mock, never()).metodo(arg);`
- Le istruzioni si azzerano dopo ogni test

### Gli argomenti: valori o matcher
- Valori precisi: `addebitaCaparra("Anna", caparra)`
- Qualunque valore: `any()`, `anyString()`, `anyInt()`
- Se un argomento è un matcher, **devono esserlo tutti**
  - Sbagliato: `addebitaCaparra("Anna", any())`
  - Giusto: `addebitaCaparra(eq("Anna"), any())`

### Errori tipici
- `@Mock` invece di `@MockitoBean`: crea un mock che Spring **non** conosce, il servizio usa ancora il bean vero
- `@MockBean`: è la vecchia annotazione, rimossa in Spring Boot 4.0
- Mock del servizio che si sta provando: il test controlla il finto, non il codice
- `when(...)` su un metodo `void`: non compila, serve `doThrow(...).when(mock)`
- `verify(pagamenti.addebitaCaparra(...))`: le parentesi sono sbagliate, si scrive `verify(pagamenti).addebitaCaparra(...)`
- Un'eccezione **controllata** configurata su un metodo che non la dichiara: Mockito la rifiuta a runtime

## Esempi teorici di utilizzo

- **Calcolo di uno sconto**: un negozio online applica una percentuale al prezzo. Non servono database né Spring: un `@Test` semplice, veloce, che prova il caso normale e quello di errore.
- **Pagamento rifiutato**: il sistema di prenotazione sale addebita una caparra a un servizio esterno. Non si può chiedere alla banca di rifiutare a comando; con `@MockitoBean` il rifiuto si simula in una riga.
- **E-mail di conferma**: dopo un ordine parte un messaggio al cliente. Nel test non si vuole spedire nulla: si sostituisce il mittente con un mock e si controlla con `verify` che sia stato chiamato.
- **Correzione di un difetto**: un utente segnala che una serie di prenotazioni resta salvata a metà. Si scrive prima il test, lo si vede **rosso**, si corregge il codice e lo si vede verde: il difetto non può tornare di nascosto.
- **Quando non usare un mock**: per verificare che il rollback annulli davvero le scritture non si mocka il repository. Il finto non ha transazioni: serve un database vero (qui H2, meglio ancora lo stesso database della produzione).

## Esempi di codice

Gli esempi Intermedio e Avanzato vanno nel progetto `soluzioni/02_prenotazione-sale`, in `src/test/java/com/sale/`. Si lanciano con `./mvnw test` (su Windows `mvnw.cmd test`); per una sola classe: `./mvnw test -Dtest=ScontoTest`.

### Base
Cosa mostra: due test con solo `@Test`, senza Spring e senza mock.

```java
package com.sale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ScontoTest {

    // la classe da provare: è qui dentro solo per avere un file unico
    static class Sconto {
        int applica(int prezzo, int percentuale) {
            if (percentuale < 0 || percentuale > 100) {
                throw new IllegalArgumentException("Percentuale non valida: " + percentuale);
            }
            return prezzo - prezzo * percentuale / 100;
        }
    }

    final Sconto sconto = new Sconto();

    @Test                                                   // JUnit esegue questo metodo come test
    void scontoDelVentiPerCento() {
        // Arrange
        int prezzo = 50;
        // Act
        int finale = sconto.applica(prezzo, 20);
        // Assert
        assertThat(finale).isEqualTo(40);
    }

    @Test                                                   // si prova anche il caso di errore
    void percentualeOltreCentoRifiutata() {
        assertThatThrownBy(() -> sconto.applica(50, 120))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("120");
    }
}
```

Output atteso (estratto):
```
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in com.sale.ScontoTest
```
- JUnit trova i due metodi annotati ed esegue ciascuno su una **nuova istanza** della classe
- Il primo segue i tre passi Arrange, Act, Assert
- Il secondo passa **solo se** l'eccezione viene lanciata
- `hasMessageContaining` controlla anche il testo del messaggio
- Cosa succede se si dimentica `@Test`: il metodo non viene eseguito e non compare nessun errore

### Intermedio
Cosa mostra: `@MockitoBean` sostituisce i pagamenti e `verify` controlla la chiamata.

```java
package com.sale;

import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest                                     // avvia il contesto Spring
class CaparraTest {

    @Autowired PrenotazioneService servizio;        // bean VERO: è quello da provare
    @Autowired PrenotazioneRepository prenotazioni; // bean VERO (database H2)
    @MockitoBean Pagamenti pagamenti;               // bean FINTO: sostituisce PagamentiSimulati

    @AfterEach
    void pulisci() {
        prenotazioni.deleteAll();
    }

    @Test
    void laCaparraVieneAddebitataAlCliente() throws Exception {
        var caparra = new BigDecimal("50");

        servizio.prenotaConCaparra("Blu", "Anna", LocalDate.of(2026, 12, 7), caparra);

        verify(pagamenti).addebitaCaparra("Anna", caparra);   // chiamato una volta, con questi argomenti
    }
}
```

Output atteso (estratto):
```
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.sale.CaparraTest
```
- Spring avvia il contesto e mette il mock al posto di `PagamentiSimulati`
- `PrenotazioneService` riceve il mock nel costruttore, senza modifiche al codice
- Il mock non ha istruzioni: `addebitaCaparra` non fa nulla, quindi la caparra risulta accettata
- `throws Exception` serve perché `prenotaConCaparra` dichiara un'eccezione controllata
- `verify` va scritto **dopo** l'azione: controlla ciò che è già successo
- Errore comune: `verify` con `"anna"` minuscolo fa fallire il test, gli argomenti sono confrontati con `equals`

### Avanzato
Cosa mostra: far fallire il mock, controllare il rollback sul database e verificare che un metodo non sia stato chiamato.

```java
package com.sale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest   // niente @Transactional: servono commit e rollback veri
class CaparraRifiutataTest {

    static final LocalDate LUNEDI = LocalDate.of(2026, 12, 7);
    static final BigDecimal CAPARRA = new BigDecimal("50");

    @Autowired PrenotazioneService servizio;
    @Autowired PrenotazioneRepository prenotazioni;
    @Autowired JdbcClient jdbc;
    @MockitoBean Pagamenti pagamenti;

    @AfterEach
    void pulisci() {
        jdbc.sql("delete from prenotazione").update();
    }

    @Test
    void caparraRifiutataAnnullaLaPrenotazione() throws Exception {
        // Arrange: il mock rifiuta qualunque caparra di Anna
        doThrow(new CaparraRifiutataException("Anna"))
                .when(pagamenti).addebitaCaparra(eq("Anna"), any());

        // Act + Assert: l'eccezione arriva al chiamante
        assertThatThrownBy(() -> servizio.prenotaConCaparra("Blu", "Anna", LUNEDI, CAPARRA))
                .isInstanceOf(CaparraRifiutataException.class);

        // Assert: sul database non è rimasto nulla (rollback vero)
        assertThat(righe()).isZero();
    }

    @Test
    void salaOccupataNessunAddebito() throws Exception {
        prenotazioni.save(new Prenotazione("Blu", "Luca", LUNEDI));

        assertThatThrownBy(() -> servizio.prenotaConCaparra("Blu", "Anna", LUNEDI, CAPARRA))
                .isInstanceOf(SalaOccupataException.class);

        verify(pagamenti, never()).addebitaCaparra(anyString(), any());   // nessuno ha pagato
        assertThat(righe()).isEqualTo(1);                                 // resta solo quella di Luca
    }

    private long righe() {
        return jdbc.sql("select count(*) from prenotazione").query(Long.class).single();
    }
}
```

Output atteso (estratto):
```
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in com.sale.CaparraRifiutataTest
```
- `doThrow(...).when(pagamenti)` si usa perché `addebitaCaparra` è `void`
- `eq("Anna")` e `any()`: due matcher, mai un valore "nudo" insieme a un matcher
- La query con `JdbcClient` legge il database, non gli oggetti in memoria
- Nel secondo test il servizio si ferma prima del pagamento: `never()` lo dimostra
- Cosa succede se si toglie `rollbackFor` dal servizio: il primo test diventa rosso (resta 1 riga)
- Cosa succede con `@Transactional` sulla classe di test: il servizio si unisce alla transazione del test, il rollback non è ancora avvenuto al momento del controllo
- Cosa succede senza `@AfterEach`: le righe di un test restano e possono far fallire il successivo

## Esercizi

### Facile
Obiettivo: scrivere due `@Test` senza Spring.
Dati: una classe `Biglietto` con il metodo `int prezzo(int eta)`: 5 euro sotto i 12 anni, 10 dai 12 in su, `IllegalArgumentException` se l'età è negativa. Scrivete anche la classe.
Risultato atteso: un test per il prezzo a 8 anni e uno per l'età negativa, entrambi verdi.

### Medio
Obiettivo: usare `@MockitoBean` e `verify` su `PrenotazioneService`.
Dati: `prenotaGiorni("Verde", "Marta", giorni)` con due giorni liberi.
Risultato atteso: il test controlla che le prenotazioni salvate siano 2 e che `Pagamenti` non sia **mai** stato chiamato. Il database si pulisce dopo il test.

### Difficile
Obiettivo: provare che il mock può comportarsi in modo diverso a seconda del cliente.
Dati: la caparra di `"Luca"` è rifiutata, quella di `"Anna"` è accettata; due giorni diversi, sala `"Blu"`.
Risultato atteso:
1. Il mock rifiuta solo Luca.
2. La prenotazione di Anna riesce; quella di Luca lancia `CaparraRifiutataException`.
3. Sul database resta **una sola** riga, di Anna.
4. `verify` controlla che l'addebito sia stato tentato per entrambi.
5. Togliete temporaneamente `rollbackFor` dal servizio e controllate che il test diventi rosso; poi ripristinatelo.
