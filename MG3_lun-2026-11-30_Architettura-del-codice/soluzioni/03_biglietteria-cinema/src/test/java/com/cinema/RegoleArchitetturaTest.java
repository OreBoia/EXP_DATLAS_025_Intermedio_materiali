package com.cinema;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class RegoleArchitetturaTest {

    private final JavaClasses classi = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())    // solo codice di produzione
            .importPackages("com.cinema");

    @Test
    void dominioEServizioSenzaPersistenza() {
        noClasses().that().resideInAnyPackage("com.cinema.dominio..", "com.cinema.servizio..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "jakarta.persistence..",
                        "org.springframework.data..",
                        "com.cinema.persistenza..")     // vieta anche di usare l'adattatore e le sue entità
                .because("dominio e servizio dipendono solo dalle porte")
                .check(classi);
    }
}
