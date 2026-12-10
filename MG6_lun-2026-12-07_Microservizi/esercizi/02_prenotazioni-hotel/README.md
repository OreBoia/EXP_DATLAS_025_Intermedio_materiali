# Esercizio Medio — Prenotazioni hotel

Il monolite **Prenotazioni hotel** funziona ed è organizzato in tre moduli, ciascuno in un suo package:

| Modulo | Package | Dati | Cosa fa |
|---|---|---|---|
| `camere` | `com.hotel.camere` | tabella `camere` | conosce le camere e il loro prezzo |
| `prenotazioni` | `com.hotel.prenotazioni` | tabella `prenotazioni` (con chiave esterna verso `camere`) | prenota una camera controllando le sovrapposizioni |
| `fatturazione` | `com.hotel.fatturazione` | tabella `fatture` (con chiave esterna verso `prenotazioni`) | emette la fattura di ogni prenotazione |

Tutti i moduli condividono **un solo database** (H2 in memoria) e `PrenotazioniService` chiama `FatturazioneService`
come un normale metodo Java.

## Requisiti
JDK 25. Maven è incluso (`./mvnw`, su Windows `mvnw.cmd`). Non servono Docker né database esterni.
Al primo avvio serve la connessione a Maven Central.

## Cosa fare
1. Verificate il punto di partenza: `./mvnw test` (3 test verdi).
2. **Scegliete per iscritto il modulo da estrarre per primo**, motivando con almeno tre criteri
   (bounded context, dati, ritmo di rilascio, carico, team). Scrivete la scelta in fondo a questo file, sotto
   "Scelta del modulo".
3. Estraete il modulo scelto in un **servizio con database proprio**:
   - le sue tabelle escono dal database condiviso e le chiavi esterne verso gli altri moduli spariscono;
   - la chiamata diretta dal modulo `prenotazioni` diventa una **porta** (interfaccia) nel package di chi la usa,
     con un **client HTTP** che la implementa;
   - il servizio estratto espone la sua API HTTP.
4. Verificate che **non resti nessuna tabella condivisa**: ogni servizio legge e scrive solo le proprie tabelle.
5. Se la prenotazione va a buon fine ma la fattura non si può emettere, che cosa succede? Scrivetelo nella
   sezione "Conseguenze" qui sotto.

## Finito quando
- `./mvnw test` è tutto verde: `PrenotazioniApiTest` non va modificato e deve passare anche dopo l'estrazione,
  oppure dovete spiegare per iscritto perché il suo contratto cambia
- nel codice non ci sono più `import` diretti tra il modulo estratto e gli altri (il collegamento è la porta)
- `Scelta del modulo` e `Conseguenze` sono compilate

## Scelta del modulo
_Da compilare: modulo scelto, tre criteri, perché gli altri due no._

## Conseguenze
_Da compilare: cosa succede se la fattura non si può emettere dopo che la prenotazione è salvata._

## API del monolite
| Metodo e percorso | Cosa fa |
|---|---|
| `POST /prenotazioni` `{"cameraId":1,"cliente":"Anna","arrivo":"2027-01-10","partenza":"2027-01-12"}` | prenota (201; 409 se la camera è occupata; 400 se la camera non esiste o le date sono sbagliate) |

Camere di partenza: `101` (id 1, 80 €/notte), `102` (id 2, 120 €/notte), `201` (id 3, 200 €/notte).
Avvio: `./mvnw spring-boot:run` (porta 8080).
