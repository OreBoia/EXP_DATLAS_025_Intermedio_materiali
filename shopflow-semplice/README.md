# ShopFlow semplice

Versione senza microservizi: ordini e magazzino in **un'unica applicazione**, con un database H2 in memoria.
Nessun Docker, nessun registro, nessuna chiamata di rete.

Stesso contratto HTTP di [shopflow-microservizi](../shopflow-microservizi/README.md), quindi un client che parla con
l'uno funziona con l'altro. Vedi anche [shopflow-client-microservizi](../shopflow-client-microservizi/README.md).

## Avvio

Serve JDK 25. Dalla cartella del progetto:

```bash
./mvnw spring-boot:run       # porta 8080
./mvnw test                  # 5 test, ciascuno con database pulito
```

Articoli di prova: `ABC-1` (100 pezzi), `ABC-2` (20), `ABC-3` (esaurito).

## Endpoint

| Metodo | Percorso | Risposta |
|---|---|---|
| POST | `/api/ordini` | 201 `{"valore": "<uuid>"}` · 409 stock insufficiente · 400 richiesta non valida |
| GET | `/api/articoli/{sku}/giacenza` | 200 `{"quantita": n}` · 404 articolo sconosciuto |

Esempio:

```bash
curl -i -H "Content-Type: application/json" -d '{
  "idCliente": "C-1",
  "righe": [{"sku": "ABC-1", "quantita": 2, "prezzo": {"importo": 10.00, "valuta": "EUR"}}]
}' http://localhost:8080/api/ordini
```

## Cosa mostra rispetto alla versione a microservizi

- Lo scarico del magazzino è una chiamata Java nella stessa transazione dell'ordine: se una riga non basta,
  il rollback annulla anche le righe già scaricate. Il test `stockInsufficienteDa409ENessunoScaricoResta` lo verifica.
- Nei microservizi la stessa operazione attraversa la rete e non può essere annullata con un solo rollback.
