package com.noleggio;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

// "Ogni livello usa solo quello sotto": controller -> service -> repository.
// All'inizio è ROSSO. Serve a controllare il vostro lavoro: cercate le violazioni a mano prima di lanciarlo.
class LivelliTest {

    @Test
    void ogniLivelloUsaSoloQuelloSotto() {
        var classi = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.noleggio");

        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Controller").definedBy("com.noleggio.controller..")
                .layer("Service").definedBy("com.noleggio.service..")
                .layer("Repository").definedBy("com.noleggio.repository..")
                .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller")
                .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service")
                .check(classi);
    }
}
