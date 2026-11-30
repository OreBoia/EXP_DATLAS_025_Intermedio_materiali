# Esercizio Difficile — Biglietteria cinema

`PrenotazioneService` usa direttamente i repository Spring Data, e le classi in `dominio` sono entità JPA.
L'obiettivo è portare il codice verso porte e adattatori: **servizio e dominio non importano più nulla da
`jakarta.persistence` né da Spring Data**.

## Requisiti
JDK 25. Maven è incluso (`./mvnw`, su Windows `mvnw.cmd`). Il database è H2 in memoria: non serve Docker.
ArchUnit è già nel `pom.xml`.

## Cosa fare
1. Verificate il punto di partenza: `./mvnw test` (8 test verdi).
2. **Prima di toccare il codice**, scrivete `src/test/java/com/cinema/RegoleArchitetturaTest.java`: una regola
   ArchUnit che vieta a `..dominio..` e `..servizio..` di dipendere da `jakarta.persistence..` e da
   `org.springframework.data..`.
3. Lanciatela e verificate che **fallisce**. Conservate l'output: è la prova che la regola controlla qualcosa.
4. Introducete la porta in uscita (un'interfaccia con i termini del dominio) e l'adattatore JPA che la implementa,
   con entità JPA separate dalle classi di dominio.
5. Rilanciate tutti i test.

## Finito quando
- la vostra regola è verde, e lo è anche dopo `./mvnw clean test`
- `BiglietteriaApiTest` è verde e non è stato modificato
- reintroducendo apposta una dipendenza da Spring Data nel servizio (per esempio un campo di tipo `JpaRepository`),
  la regola torna rossa. Un `import` non usato non basta: ArchUnit analizza il codice compilato

## Suggerimenti
- Il servizio può continuare a usare `@Service` e `@Transactional`: non sono né JPA né Spring Data.
- La regola del passo 2 basta? Provate a far usare al servizio un'entità JPA del package dell'adattatore,
  senza importare nulla di `jakarta.persistence`: la regola se ne accorge?
- Se un test fallisce dopo il refactoring, chiedetevi che cosa faceva JPA «da solo» sugli oggetti che il servizio
  modificava.
- `data.sql` scrive nelle tabelle `spettacoli`: se rinominate le classi, lasciate invariati i nomi delle tabelle.
- Facoltativo: spostate le regole (massimo posti, posto esistente, annullamento) dentro il dominio e testatele
  senza avviare Spring.

## API
| Metodo e percorso | Cosa fa |
|---|---|
| `POST /prenotazioni` `{"spettacoloId":1,"cliente":"Anna","posti":[4,5]}` | prenota (201; 404, 409, 422) |
| `GET /prenotazioni/{id}` | dettaglio |
| `POST /prenotazioni/{id}/annullamento` | annulla e libera i posti |

Spettacoli di prova: `1` Metropolis (50 posti, 8,50), `2` La strada (10 posti, 7,00).
Avvio: `./mvnw spring-boot:run` (porta 8080).
