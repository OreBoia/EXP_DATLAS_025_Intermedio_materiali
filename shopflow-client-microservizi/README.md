# ShopFlow client microservizi

Facciata HTTP sopra [shopflow-microservizi](../shopflow-microservizi/README.md). Non ha database né logica di magazzino:
inoltra le chiamate a `order-service` e `inventory-service`, trovati per nome tramite il registro Eureka.

Ha lo stesso contratto di [shopflow-semplice](../shopflow-semplice/README.md): chi chiama non sa cosa c'è dietro.

## Avvio

Prima si avviano i servizi di `shopflow-microservizi` (vedi il suo README): registry (8761), inventory-service (8082)
e order-service (8081), con PostgreSQL. Poi, da questa cartella:

```bash
./mvnw spring-boot:run       # porta 8090
```

Il client vede i servizi dopo qualche secondo (registro letto ogni 5 secondi, impostato in `application.properties`).
Se un servizio non è registrato, la risposta è 503.

## Endpoint

| Metodo | Percorso | Inoltrato a |
|---|---|---|
| POST | `/api/ordini` | `order-service` · `POST /api/ordini` |
| GET | `/api/articoli/{sku}/giacenza` | `inventory-service` · `GET /api/articoli/{sku}/giacenza` |

Stato e corpo della risposta del servizio arrivano invariati (201, 409, 404, 400). Se il servizio non risponde, o
non è registrato su Eureka, il client risponde 503 `application/problem+json`.

```bash
curl -s http://localhost:8090/api/articoli/ABC-1/giacenza
curl -s -H "Content-Type: application/json" -d '{
  "idCliente": "C-1",
  "righe": [{"sku": "ABC-1", "quantita": 2, "prezzo": {"importo": 10.00, "valuta": "EUR"}}]
}' http://localhost:8090/api/ordini
```

## Come è fatto

- `ClientConfig`: due `RestClient`, uno per servizio, con base URL `http://order-service` e `http://inventory-service`.
  Il builder è `@LoadBalanced`, quindi il nome viene risolto con Eureka. Timeout: 1 s di connessione, 2 s di lettura.
- `Inoltro`: esegue la chiamata con `exchange`, che non lancia eccezioni sui codici 4xx e 5xx, e copia la risposta.
- Il client non si registra su Eureka (`register-with-eureka=false`): legge soltanto il registro.
