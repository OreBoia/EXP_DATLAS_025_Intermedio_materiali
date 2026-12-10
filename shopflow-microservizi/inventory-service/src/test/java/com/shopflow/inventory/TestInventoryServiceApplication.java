package com.shopflow.inventory;

import org.springframework.boot.SpringApplication;

// Avvia il servizio con PostgreSQL in Testcontainers, senza compose.yaml: ./mvnw spring-boot:test-run
public class TestInventoryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(InventoryServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}
