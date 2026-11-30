# ShopFlow

Progetto fil rouge del corso **Java e Spring Boot Intermedio (EXP_DATLAS_025)**: monolite modulare su
**Java 25 + Spring Boot 4.1.2**, con il codice delle slide MG1–MG5. Piano, scelte e verifiche: [PIANO.md](PIANO.md).

## Requisiti

- JDK 25
- Docker (PostgreSQL per l'avvio e per i test con Testcontainers)
- Maven non serve: si usa `./mvnw`

## Avvio

```bash
./mvnw spring-boot:run          # avvia anche PostgreSQL da compose.yaml (spring-boot-docker-compose)
# oppure, senza compose.yaml, con PostgreSQL in Testcontainers:
./mvnw spring-boot:test-run
```

All'avvio vengono caricati tre articoli di prova: `ABC-1` (100 pezzi), `ABC-2` (20), `ABC-3` (esaurito).

```bash
# crea un ordine
curl -X POST localhost:8080/ordini -H 'Content-Type: application/json' \
  -d '{"idCliente":"C-1","righe":[{"sku":"ABC-1","quantita":2,"prezzo":{"importo":"10.00","valuta":"EUR"}}]}'
# -> {"valore":"<uuid>"}

curl localhost:8080/ordini/<uuid>                            # v1 (default): totale come numero
curl -H "X-API-Version: 2.0" localhost:8080/ordini/<uuid>    # v2: totale con valuta, creatoIl
curl -H "X-API-Version: 9.9" localhost:8080/ordini/<uuid>    # 400: versione non supportata
```

Errori previsti: `ABC-3` → **409** (stock insufficiente, rollback); totale oltre 1000 EUR → **422** (pagamento rifiutato,
rollback dell'ordine ma il tentativo resta in `tentativi_pagamento`).

## Test

```bash
./mvnw verify                                        # 29 test; quelli con Spring usano Testcontainers
./mvnw dependency:tree | grep hibernate-core         # -> 7.4.13.Final
```

| Test | Cosa verifica | Giornata |
|---|---|---|
| `DenaroTest`, `OrdineTest` | value object, aggregato, stati sealed, `Result` e guardie `when` | MG1, MG3 |
| `ArchitetturaTest` | `ApplicationModules.verify()` e regola ArchUnit sul dominio | MG3 |
| `OrdineControllerVersioniTest` | v1, v2, 400 per versione non supportata, date ISO con Jackson 3 | MG2 |
| `MagazzinoGatewayTest` | client `@HttpExchange`, `@Nullable`, `@Retryable`, traduzione errori HTTP in `Result` | MG2, MG4 |
| `AuditAspectTest` | aspect su chiamata esterna e self-invocation | MG4 |
| `CreaOrdineServiceTest` | rollback reale, `rollbackFor`, `REQUIRES_NEW` | MG5 |
| `FlussoOrdineTest` | flusso HTTP completo con `RestTestClient`, evento dopo il commit, registro eventi | MG2, MG4, MG5 |

## Moduli

```
com.shopflow
 ├─ comune/      Denaro, Result, versionamento API, audit, resilienza (modulo OPEN)
 ├─ ordini/      API (CreaOrdine, OrdineId, RichiestaOrdine, OrdineConfermato, StatoOrdine, ErroreOrdine)
 │   ├─ spi/     ScaricoMagazzino, StockInsufficienteException (interfaccia nominata)
 │   ├─ client/  MagazzinoClient @HttpExchange + MagazzinoGateway (servizio remoto di MG6)
 │   ├─ dominio/ Ordine, RigaOrdine, OrdineRepository: niente Spring né JPA
 │   └─ interno/ servizi, adattatori JPA e REST, aspect
 ├─ magazzino/   scarico con @Version, spedizioni da preparare (listener di OrdineConfermato)
 └─ pagamenti/   gestore simulato (rifiuta oltre shopflow.pagamenti.soglia-massima)
```

## Non ancora incluso

MG6–MG9 (microservizi, Kafka/ActiveMQ, OAuth2, saga e outbox) trasformano ShopFlow in più servizi
(`order-service`, `inventory-service`, `payment-service`): vanno costruiti come passo successivo.
