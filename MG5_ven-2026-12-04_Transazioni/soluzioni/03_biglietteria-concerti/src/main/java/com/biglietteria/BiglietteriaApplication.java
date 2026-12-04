package com.biglietteria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.resilience.annotation.EnableResilientMethods;

@SpringBootApplication
@EnableResilientMethods   // senza questa riga @Retryable non ha effetto
public class BiglietteriaApplication {

    public static void main(String[] args) {
        SpringApplication.run(BiglietteriaApplication.class, args);
    }
}
