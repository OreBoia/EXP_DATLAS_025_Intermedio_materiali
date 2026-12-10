# Esercizio Difficile — Consegne a domicilio: due microservizi da zero

Qui non c'è un progetto di partenza: **lo costruite voi**, come due microservizi che si parlano via HTTP.
Il secondo chiama il primo, e il primo si guasta.

## Il sistema

| Servizio | Porta | Cosa fa |
|---|---|---|
| `tariffe-service` | 8081 | calcola il prezzo di una consegna; si guasta (vedi Parte A) |
| `consegne-service` | 8080 | registra le consegne; per ognuna chiede il prezzo a `tariffe-service` |

## Requisiti
JDK 25 e Maven. Niente Docker: i dati stanno in memoria.

Ogni servizio è un progetto Maven indipendente, in una cartella propria, dentro una cartella `consegne-domicilio/`:

```
consegne-domicilio/
 ├─ tariffe-service/      progetto Maven, porta 8081
 └─ consegne-service/     progetto Maven, porta 8080
```

- Parent `spring-boot-starter-parent` 4.1.2, `java.version` 25.
- `consegne-service` dipende da `spring-boot-starter-webmvc` e `spring-boot-starter-restclient`; `tariffe-service` da
  `spring-boot-starter-webmvc`. Per i test, entrambi: `spring-boot-starter-webmvc-test` e `spring-boot-resttestclient`.
- `mvnw`, `mvnw.cmd` e `.mvn/` copiateli da un altro esercizio del corso (per esempio `01_anagrafica-clienti`), oppure
  generate il progetto da start.spring.io.

Gli indirizzi e le porte sopra sono fissi: la prova di carico della Parte C li usa.

---

## Parte A — `tariffe-service`

1. `GET /tariffe?km=N` risponde `{"prezzo": ...}`, con prezzo = **3,50 + 0,40 × km**, a due decimali (per 5 km: `5.50`).
2. **Il guasto.** Le richieste valide si numerano dall'avvio del servizio, a partire da 1. Le richieste numero 3, 6, 9…
   rispondono 200 **dopo un secondo** di attesa. Tutte le altre rispondono **503 subito**.
3. `km` negativo: risposta 400, e la richiesta **non** si conta.
4. `GET /tariffe/statistiche` risponde `{"richieste": N}`, dove N è il numero di richieste valide ricevute. La prova di
   carico legge questo valore per contare i tentativi: il formato va rispettato.
5. **Test**: almeno 2. Uno deve verificare la sequenza 503, 503, poi 200 dopo un ritardo, e il conteggio nelle statistiche.

## Parte B — `consegne-service`

1. `POST /consegne` con `{"cliente":"Anna Rossi","zona":"centro","km":5}`: chiama `tariffe-service`, salva la consegna
   in memoria e risponde **201** con l'header `Location` e il corpo della consegna (`id`, `cliente`, `zona`, `km`,
   `prezzo`). Se `tariffe-service` non risponde dopo i tentativi, la consegna **non** viene creata e si risponde **503**.
2. `GET /consegne/{id}`: 200 con la consegna, oppure 404.
3. **Il client verso `tariffe-service` deve essere robusto.** Tre cose:
   - **Timeout** di connessione e di lettura. Sceglieteli e scrivete perché, tenendo conto che il guasto dura 1 secondo.
   - **`@Retryable`** solo sugli errori transitori (errore di rete, timeout, 503). I 4xx non si ripetono.
     Scegliete numero di tentativi e attese e motivatele. Per attivarlo serve `@EnableResilientMethods` su una classe
     `@Configuration`. Le annotazioni sono in `org.springframework.resilience.annotation`.
   - **`@ConcurrencyLimit(3)`** sul metodo che chiama `tariffe-service`.
4. **Chiave di idempotenza.** `POST /consegne` accetta l'header facoltativo `Idempotency-Key`. Con una chiave già usata
   non si crea una seconda consegna: si risponde **200** con la consegna già creata, senza chiamare `tariffe-service`.
5. **Test**: almeno 3, in `consegne-service`: consegna creata (201) e letta; stessa chiave due volte, una sola consegna;
   `tariffe-service` non disponibile, 503. Per questi test sostituite il client di `tariffe-service` con un mock:
   il servizio tariffe non deve essere avviato.

## Parte C — la prova di carico

1. Avviate i due servizi, ognuno nella sua cartella con `./mvnw spring-boot:run`.
2. Copiate `ProvaCarico.java` (in questa cartella dell'esercizio) dentro `consegne-domicilio/` ed eseguite
   `java ProvaCarico.java 20`. Il programma manda 20 consegne contemporanee e stampa gli esiti HTTP, i tentativi fatti
   verso `tariffe-service` e il tempo totale. Non si modifica.
3. Eseguite la prova **due volte**: con `@ConcurrencyLimit(3)`, e poi senza (commentate la riga, riavviate
   `consegne-service`, riprovate). Riportate i numeri nella sezione Risultati.

## Domande

Rispondete per iscritto nella sezione Risposte.

1. Con il limite il tempo cresce, ma i fallimenti restano. Perché? In quali condizioni il limite proteggerebbe davvero il
   servizio?
2. Perché un `POST` di creazione di una consegna non va ripetuto senza chiave di idempotenza? Descrivete il caso in cui la
   risposta si perde sulla rete.
3. La vostra chiave di idempotenza ha un limite: due richieste identiche arrivate nello stesso istante possono passare
   entrambe il controllo. Come lo chiudereste? (Indizi: un lock per chiave; un vincolo unico nel database.)

## Finito quando

- Entrambi i progetti: `./mvnw test` è verde.
- I test sono quelli richiesti: almeno 2 in `tariffe-service`, almeno 3 in `consegne-service`.
- La prova di carico è eseguita con e senza limite, e i numeri sono nella tabella Risultati.
- Le tre domande hanno una risposta scritta.

## Risultati

| Modo | Esiti HTTP | Tentativi verso `tariffe-service` | Tempo |
|---|---|---|---|
| con `@ConcurrencyLimit(3)` | | | |
| senza limite | | | |

## Risposte

**1.**

**2.**

**3.**
