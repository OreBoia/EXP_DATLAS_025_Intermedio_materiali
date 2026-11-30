package com.negozio;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class RegoleArchitetturaTest {

    private final JavaClasses classi = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())    // solo codice di produzione
            .importPackages("com.negozio");

    @Test
    void dominioSenzaFramework() {
        noClasses().that().resideInAPackage("com.negozio.buoni.dominio..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..")
                .because("il dominio deve restare testabile senza framework")
                .check(classi);
    }
}
