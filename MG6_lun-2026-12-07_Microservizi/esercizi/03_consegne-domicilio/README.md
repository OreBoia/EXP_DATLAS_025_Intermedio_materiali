# Esercizio Difficile — Consegne a domicilio

Il servizio **tariffe** (che calcola il prezzo di una consegna) è guasto nel modo che incontrano i servizi veri:
risponde **503 a due richieste su tre** e impiega **un secondo** a rispondere alla terza.

In `src/test` c'è il simulatore [TariffeSimulatore](src/test/java/com/consegne/tariffa/TariffeSimulatore.java):
serve per i test, non va modificato.

Il chiamante di partenza, [TariffaClient](src/main/java/com/consegne/tariffa/TariffaClient.java), chiama il servizio
**senza timeout, senza retry e senza limiti**. Va reso robusto.

## Requisiti
JDK 25. Maven è incluso (`./mvnw`, su Windows `mvnw.cmd`). Non servono Docker né altri servizi:
il simulatore parte dentro i test.

## Cosa fare
1. Verificate il punto di partenza: `./mvnw test` (1 test verde: il simulatore si comporta come descritto).
2. Scrivete `TariffaClientTest` in `src/test`. Il simulatore si avvia nel test e il suo indirizzo va passato a
   `tariffe.url` con `@DynamicPropertySource`.
   Il primo test dimostra che il chiamante ingenuo **fallisce** davanti a un 503.
3. Costruite il chiamante robusto in `TariffaClient`:
   - **timeout** sulla chiamata (sceglietene i valori e motivateli: il servizio impiega un secondo);
   - **`@Retryable`** (`org.springframework.resilience.annotation`) sulla chiamata: ritentate solo gli errori
     transitori (503, timeout), non gli errori del cliente. Per attivarla serve `@EnableResilientMethods` su una
     classe `@Configuration`;
   - **`@ConcurrencyLimit(3)`** sulla chiamata: al massimo tre chiamate contemporanee verso il servizio.
4. Lanciate **20 richieste contemporanee** verso il chiamante (per esempio con un `ExecutorService` di thread virtuali)
   e misurate, nel test, due cose: quanti tentativi ha ricevuto il simulatore (`simulatore.richieste()`) e il tempo
   totale. Fatelo **con e senza** `@ConcurrencyLimit` e riportate i numeri nel test o qui sotto.
5. Spiegate per iscritto perché la richiesta di **creazione di una consegna** (`POST`) non deve essere ripetuta
   senza una **chiave di idempotenza**. Ricordate che un `POST` ripetuto può creare la stessa consegna due volte.

## Finito quando
- `./mvnw test` è tutto verde: il simulatore, il vostro `TariffaClientTest` con il chiamante robusto
- il test del chiamante ingenuo è stato visto rosso prima delle correzioni
- i numeri del punto 4 (tentativi e tempo, con e senza limite) sono riportati qui sotto
- la spiegazione del punto 5 è scritta qui sotto

## Risultati
_Da compilare: tentativi e tempo totale, con e senza `@ConcurrencyLimit(3)`._

## Perché il POST non si ripete
_Da compilare._
