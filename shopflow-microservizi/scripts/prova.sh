#!/usr/bin/env bash
# Prova il flusso completo con registry (8761), inventory-service (8082) e order-service (8081) avviati
ORDINI=${ORDINI:-http://localhost:8081}
MAGAZZINO=${MAGAZZINO:-http://localhost:8082}

giacenza() { curl -s "$MAGAZZINO/api/articoli/$1/giacenza"; echo; }

ordine() {   # sku quantita prezzo
    curl -s -m 15 -w '  -> HTTP %{http_code} in %{time_total}s\n' -X POST "$ORDINI/api/ordini" \
        -H 'Content-Type: application/json' \
        -d "{\"idCliente\":\"C-1\",\"righe\":[{\"sku\":\"$1\",\"quantita\":$2,\"prezzo\":{\"importo\":\"$3\",\"valuta\":\"EUR\"}}]}"
}

echo "== 1. ordine valido (201)";            giacenza ABC-1; ordine ABC-1 2 10.00; giacenza ABC-1
echo "== 2. articolo esaurito (409)";        ordine ABC-3 1 10.00
echo "== 3. articolo sconosciuto (400)";     ordine XYZ 1 10.00
echo "== 4. pagamento rifiutato (422): l'ordine è annullato, ma il magazzino RESTA scaricato (si risolve in MG9)"
giacenza ABC-1; ordine ABC-1 1 1500.00; giacenza ABC-1
echo "== 5. ora fermare inventory-service (Ctrl+C) e rilanciare: ordine ABC-1 deve dare 503, senza restare appeso"
