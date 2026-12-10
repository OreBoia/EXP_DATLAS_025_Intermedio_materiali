package com.shopflow.clientmicroservizi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Facciata HTTP sopra shopflow-microservizi. Ha lo stesso contratto di shopflow-semplice:
// chi chiama non sa se dietro c'è un monolite o i microservizi.
@SpringBootApplication
public class ClientMicroserviziApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClientMicroserviziApplication.class, args);
    }
}
