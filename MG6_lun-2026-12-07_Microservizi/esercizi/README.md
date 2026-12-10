# MG6 — Applicazioni di partenza degli esercizi

| Livello | Cartella | Tema | Stato iniziale |
|---|---|---|---|
| Facile | [01_anagrafica-clienti](01_anagrafica-clienti/README.md) | Client dichiarativo `@HttpExchange` verso un servizio, 404 come `Optional.empty()` | 3 test verdi: il servizio funziona; il client lo scrive chi svolge l'esercizio |
| Medio | [02_prenotazioni-hotel](02_prenotazioni-hotel/README.md) | Estrazione di un modulo da un monolite con database condiviso | 3 test verdi; la scelta del modulo e l'estrazione le fa chi svolge l'esercizio |
| Difficile | [03_consegne-domicilio](03_consegne-domicilio/README.md) | Due microservizi da zero: un servizio che si guasta e un chiamante robusto (timeout, `@Retryable`, `@ConcurrencyLimit`, chiave di idempotenza) | Nessun progetto di partenza: lo creano gli studenti; lo script di misura è fornito |

Ogni cartella è un progetto Maven autonomo (Java 25, Spring Boot 4.1.2, le stesse versioni di ShopFlow).
Si apre da sola nell'IDE e si lancia con `./mvnw test`. Serve la connessione a Maven Central al primo avvio;
Docker non serve.

Le applicazioni non sono ShopFlow: sono applicazioni d'esempio dei tre casi della slide, così ciascun esercizio
parte da zero e non tocca `shopflow/` né `shopflow-microservizi/`.
