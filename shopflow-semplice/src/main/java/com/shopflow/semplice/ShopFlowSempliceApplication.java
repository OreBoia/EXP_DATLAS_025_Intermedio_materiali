package com.shopflow.semplice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Versione semplice di ShopFlow: un'applicazione, un database, nessuna chiamata di rete.
// Il contratto HTTP è lo stesso di shopflow-microservizi, così i client non cambiano.
@SpringBootApplication
public class ShopFlowSempliceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShopFlowSempliceApplication.class, args);
    }
}
