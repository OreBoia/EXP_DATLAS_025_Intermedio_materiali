# Esercizio Medio — Prenotazione sale

Il servizio [PrenotazioneService](src/main/java/com/sale/PrenotazioneService.java) compila e i test presenti sono verdi,
ma contiene **tre difetti di transazione**:

- un metodo `@Transactional` chiamato con `this` da un altro metodo della stessa classe;
- un'eccezione controllata che non provoca rollback;
- un'annotazione su un metodo `private`.

## Requisiti
JDK 25. Maven è incluso (`./mvnw`, su Windows `mvnw.cmd`). Il database è H2 in memoria: Docker non serve.
Al primo avvio serve la connessione a Maven Central.

## Regole del servizio
- `prenotaOgniSettimana`: la serie si prenota tutta o niente. Se una settimana è occupata, non resta nessuna
  prenotazione.
- `prenotaConCaparra`: se la caparra è rifiutata, la prenotazione non esiste.
- `sposta`: la prenotazione passa al nuovo giorno; se la sala è occupata, l'operazione è rifiutata.

## Cosa fare
1. Verificate il punto di partenza: `./mvnw test` (3 test verdi).
2. In [PrenotazioneServiceTest](src/test/java/com/sale/PrenotazioneServiceTest.java) scrivete **tre test**, uno per
   difetto, a partire dalle regole qui sopra. Devono **fallire**.
3. Correggete un difetto alla volta, rilanciando i test dopo ogni correzione.
4. Per ciascun difetto spiegate la causa.

## Suggerimenti
- Controllate il risultato con una query diretta (`JdbcClient`), non con gli oggetti in memoria.
- Per far rifiutare la caparra, configurate il mock `pagamenti` con `doThrow(...)`.
- `TransactionSynchronizationManager.isActualTransactionActive()` dice se in un punto c'è una transazione.
- In `application.properties` c'è, commentato, il log `TRACE` delle transazioni.

## Finito quando
- `./mvnw test` è tutto verde: i 3 test iniziali e i vostri 3
- ognuno dei vostri test è stato visto rosso prima della correzione
