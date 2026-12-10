# Esercizio Facile — Anagrafica clienti

Il servizio **Anagrafica clienti** è già funzionante: espone `GET /clienti/{id}` e `POST /clienti` e i suoi test sono verdi.
Manca il **lato client**: l'applicazione che la chiama non ha ancora un modo per parlarle.

## Requisiti
JDK 25. Maven è incluso (`./mvnw`, su Windows `mvnw.cmd`). Non servono database né Docker.
Al primo avvio serve la connessione a Maven Central.

## Cosa fare
1. Verificate il punto di partenza: `./mvnw test` (3 test verdi).
2. Scrivete un'interfaccia `ClienteClient` annotata `@HttpExchange` con due metodi:
   - `GET /clienti/{id}`
   - `POST /clienti`
3. L'indirizzo del servizio viene da `anagrafica.url` in `application.properties`: non scrivetelo nel codice.
   Per creare il client dichiarativo usate un `RestClient` configurato con quell'indirizzo.
4. Scrivete un test (per esempio con `MockRestServiceServer`) che **simula il servizio**:
   quando risponde 404, il metodo che cerca un cliente deve restituire `Optional.empty()` invece di lanciare un'eccezione HTTP.
   Il test deve **fallire** prima di aggiungere la gestione del 404.

## Finito quando
- `./mvnw test` è tutto verde: i 3 test iniziali e il vostro test del client
- il vostro test è stato visto rosso prima della gestione del 404
- `ClientiApiTest` non va modificato

## API del servizio
| Metodo e percorso | Cosa fa |
|---|---|
| `GET /clienti/{id}` | un cliente (200), o 404 se non esiste |
| `POST /clienti` `{"nome":"Luca","email":"luca@example.com"}` | crea un cliente (201, con `Location`) |

Avvio del servizio: `./mvnw spring-boot:run` (porta 8080).
