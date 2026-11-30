package com.noleggio;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class NoleggioApplication {

    public static void main(String[] args) {
        SpringApplication.run(NoleggioApplication.class, args);
    }

    @Bean
    Clock orologio() {
        return Clock.systemUTC();
    }
}
