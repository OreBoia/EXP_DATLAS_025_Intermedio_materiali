package com.shopflow;

import org.springframework.boot.SpringApplication;

// Avvia il servizio con PostgreSQL in Testcontainers, senza compose.yaml: ./mvnw spring-boot:test-run
public class TestOrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(OrderServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}
