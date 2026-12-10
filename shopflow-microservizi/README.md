# ShopFlow a microservizi (MG6)

Copia di `../shopflow` (stato di fine MG5, che resta invariato) con il magazzino estratto in un servizio a sé.
**Java 25, Spring Boot 4.1.2, Spring Cloud 2025.1.5.** Piano, scelte ed esito delle verifiche: [PIANO.md](PIANO.md).

| Cartella | Porta | Database | Contenuto |
|---|---|---|---|
| `registry` | 8761 | – | Eureka server (console: http://localhost:8761) |
| `order-service` | 8081 | `orders` | ordini e pagamenti |
| `inventory-service` | 8082 | `inventory` | magazzino |

## Requisiti

JDK 25 e Docker. La porta 5432 deve essere libera: fermare il PostgreSQL di `../shopflow` se è attivo.

## Avvio

Tre terminali, partendo ogni volta da questa cartella. PostgreSQL (`compose.yaml`) parte da solo con il primo servizio
che ne ha bisogno.

```bash
cd registry          && ./mvnw spring-boot:run
cd inventory-service && ./mvnw spring-boot:run
cd order-service     && ./mvnw spring-boot:run
```

Poi, in un quarto terminale, `scripts/prova.sh`. Dopo l'avvio possono servire alcuni secondi (con i tempi di default
anche 30–60) prima che `order-service` veda `inventory-service`: nel frattempo risponde 503.

```bash
docker compose down        # ferma PostgreSQL (non lo fanno i servizi quando si chiudono)
docker compose down -v     # ...e azzera i dati
```

I database `orders` e `inventory` sono creati da `docker/init-db.sql` alla prima creazione del container.
I log sono in JSON (ECS); per leggerli: `./mvnw spring-boot:run | jq -R 'fromjson? | .message'`.

## Test

```bash
./mvnw verify              # tutti i servizi: 46 test; servono i container (Testcontainers)
```

| Test | Servizio | Cosa verifica |
|---|---|---|
| `ScaricoMagazzinoHttpTest` | order | traduzione di 409, 404, 503, timeout (`MockRestServiceServer`) |
| `DisponibilitaRetryTest` | order | 3 tentativi sulle letture, nessun retry sui 4xx |
| `InventoryClientDiscoveryTest` | order | chiamata per nome, header `traceparent`, timeout, builder di default non bilanciato |
| `NessunaIstanzaTest` | order | nessuna istanza registrata → magazzino non disponibile |
| `FlussoOrdineTest`, `CreaOrdineServiceTest` | order | flusso HTTP e rollback, con il magazzino sostituito da mock |
| `ArchitetturaTest` | order | moduli `comune`, `ordini`, `pagamenti`; dominio senza framework |
| `ArticoliControllerTest` | inventory | il contratto: 204, 400, 404, 409, 503 |
| `ScaricoConRetryTest` | inventory | `@Version` + retry, due scarichi concorrenti |
| `RegistryApplicationTest` | registry | Spring Cloud parte con Boot 4.1.2 |

## Prove da fare in aula

**Guasto.** Fermare `inventory-service` e inviare un ordine: 503 in meno di un secondo.

**Tempi di Eureka.** Avviare tutti e tre con il profilo `lab`
(`./mvnw spring-boot:run -Dspring-boot.run.profiles=lab`), poi chiudere di forza `inventory-service` (`kill -9`):
l'istanza sparisce dal registro dopo circa 35 secondi. Con `Ctrl+C` si cancella da sola, subito.

**Due istanze.**

```bash
cd inventory-service && ./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8083
```

Attenzione: ogni ordine con una riga fa una GET e una POST, e con la rotazione a turno le POST finiscono sempre sulla
stessa istanza. Per vedere gli scarichi su entrambe servono ordini con **due** articoli.

**Trace ID.** Un ordine valido produce righe con lo stesso `traceId` nei log dei due servizi.

**Transazione che non basta.** Il passo 4 di `scripts/prova.sh`: il pagamento è rifiutato, l'ordine è annullato,
ma il magazzino resta scaricato. Si risolve in MG9.

## Cosa non fa (ancora)

- `OrdineConfermato` non esce da `order-service`: le spedizioni da preparare non vengono registrate (MG7).
- `pagamenti` resta un modulo di `order-service`; nessuna saga né outbox (MG9); nessuna sicurezza (MG8).
