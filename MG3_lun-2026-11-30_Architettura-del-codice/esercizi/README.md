# MG3 — Applicazioni di partenza degli esercizi

| Livello | Cartella | Tema | Stato iniziale |
|---|---|---|---|
| Facile | [noleggio-biciclette](01_noleggio-biciclette/README.md) | Applicazione a livelli con dipendenze nel verso sbagliato | 6 test di comportamento verdi, `LivelliTest` rosso |
| Medio | [prenotazioni-palestra](02_prenotazioni-palestra/README.md) | Moduli e confini con Spring Modulith | 8 test verdi; il test dei confini lo scrive chi svolge l'esercizio |
| Difficile | [biglietteria-cinema](03_biglietteria-cinema/README.md) | Porta in uscita e adattatore JPA, regola ArchUnit | 8 test verdi; la regola la scrive chi svolge l'esercizio |

Ogni cartella è un progetto Maven autonomo (Java 25, Spring Boot 4.1.2, le stesse versioni di ShopFlow).
Si apre da sola nell'IDE e si lancia con `./mvnw test`. Serve la connessione a Maven Central al primo avvio;
Docker non serve.
