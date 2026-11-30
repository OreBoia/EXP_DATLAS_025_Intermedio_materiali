package com.negozio;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

// Ogni sotto-package diretto è un modulo
@SpringBootApplication
public class BuoniApplication {

    public static void main(String[] args) {
        SpringApplication.run(BuoniApplication.class, args);
    }

    @Bean
    Clock orologio() {
        return Clock.systemDefaultZone();
    }
}
