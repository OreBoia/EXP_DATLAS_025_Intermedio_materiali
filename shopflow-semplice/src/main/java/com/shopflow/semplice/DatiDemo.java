package com.shopflow.semplice;

import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;

// Articoli di prova: gli stessi di shopflow-microservizi/inventory-service
@Component
@ConditionalOnBooleanProperty(name = "shopflow.dati-demo", matchIfMissing = true)
class DatiDemo implements ApplicationRunner {

    private final ArticoloRepository articoli;

    DatiDemo(ArticoloRepository articoli) {
        this.articoli = articoli;
    }

    @Override
    public void run(ApplicationArguments args) {
        articoli.saveAll(List.of(
                new Articolo("ABC-1", "Tazza ShopFlow", 100),
                new Articolo("ABC-2", "Maglietta ShopFlow", 20),
                new Articolo("ABC-3", "Zaino ShopFlow", 0)));
    }
}
