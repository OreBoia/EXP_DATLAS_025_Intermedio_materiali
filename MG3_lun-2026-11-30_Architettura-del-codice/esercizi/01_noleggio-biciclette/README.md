# Esercizio Facile — Noleggio biciclette

Applicazione a livelli: `controller` → `service` → `repository`. Il package `modello` contiene i dati e può essere
usato da tutti i livelli. Funziona, ma in alcuni punti la regola **«ogni livello usa solo quello sotto»** non è
rispettata.

## Requisiti
JDK 25. Maven è incluso (`./mvnw`, su Windows `mvnw.cmd`). Non servono database né Docker.

## Cosa fare
1. Verificate il punto di partenza: `./mvnw test -Dtest=NoleggioApiTest` (6 test verdi).
2. Leggete il codice e annotate le violazioni trovate: quale classe usa cosa, e perché è un problema.
3. Confrontate la vostra lista con il test: `./mvnw test -Dtest=LivelliTest` (rosso).
4. Spostate il codice finché le dipendenze vanno solo verso il basso.

## Finito quando
- `./mvnw test` è tutto verde (7 test)
- il comportamento dell'API non è cambiato: `NoleggioApiTest` non va modificato
- `LivelliTest` non va modificato; non vale spostare classi in package fuori dai tre livelli per «nasconderle»
  al test (eccetto i semplici dati, in `modello`)

## API
| Metodo e percorso | Cosa fa |
|---|---|
| `GET /biciclette/disponibili` | elenco delle biciclette libere |
| `POST /noleggi` `{"biciclettaId":"B1","cliente":"Anna"}` | avvia un noleggio (201; 409 se non disponibile) |
| `POST /noleggi/{id}/restituzione` | chiude il noleggio e calcola il costo |
| `GET /noleggi/{id}` | dettaglio |

Avvio: `./mvnw spring-boot:run` (porta 8080).
