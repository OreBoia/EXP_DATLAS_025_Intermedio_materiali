package com.palestra;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

// Ogni sotto-package diretto (abbonamenti, corsi) è un modulo
@SpringBootApplication
public class PalestraApplication {

    public static void main(String[] args) {
        SpringApplication.run(PalestraApplication.class, args);
    }

    @Bean
    Clock orologio() {
        return Clock.systemDefaultZone();
    }
}
