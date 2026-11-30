# Esercizio Medio — Prenotazioni palestra

Monolite modulare con due moduli, `corsi` e `abbonamenti`. Il modulo `corsi` usa una **classe interna** di
`abbonamenti`. Il compilatore non dice nulla: serve un test.

## Requisiti
JDK 25. Maven è incluso (`./mvnw`, su Windows `mvnw.cmd`). Non servono database né Docker.
Le dipendenze di Spring Modulith sono già nel `pom.xml`.

## Cosa fare
1. Verificate il punto di partenza: `./mvnw test` (8 test verdi).
2. Scrivete `src/test/java/com/palestra/ArchitetturaTest.java`: un test Spring Modulith che verifica i confini
   tra i moduli.
3. Lanciatelo: deve **fallire**. Leggete il messaggio: quale modulo sbaglia, quale tipo usa, a chi appartiene?
4. Correggete il problema, in uno di questi due modi:
   - esporre un'API nel package del modulo (`com.palestra.abbonamenti`), oppure
   - aprire un'interfaccia nominata (`@NamedInterface`)
5. Rilanciate: il test deve tornare verde.

## Finito quando
- `./mvnw test` è tutto verde, compreso il vostro `ArchitetturaTest`
- `IscrizioniApiTest` non è stato modificato

## Domande per la discussione
- Dove sta ora la regola «abbonamento valido» (non sospeso e non scaduto)? In quale modulo dovrebbe stare?
- Spostare `AbbonamentoArchivio` e `Abbonamento` nel package radice farebbe passare il test: perché non è una buona
  soluzione?
- Come cambiereste `allowedDependencies` per dichiarare che `corsi` dipende da `abbonamenti` e non viceversa?

## API
| Metodo e percorso | Cosa fa |
|---|---|
| `GET /corsi` | elenco dei corsi con i posti liberi |
| `POST /corsi/{corsoId}/iscrizioni` `{"socioId":"anna"}` | iscrive un socio (201; 404, 409, 422) |

Soci di prova: `anna`, `bruno` (scade oggi), `carla` (scaduto), `dario` (sospeso), `elena`.
Avvio: `./mvnw spring-boot:run` (porta 8080).
