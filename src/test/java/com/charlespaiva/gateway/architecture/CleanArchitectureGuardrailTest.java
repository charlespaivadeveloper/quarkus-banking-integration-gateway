package com.charlespaiva.gateway.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class CleanArchitectureGuardrailTest {

    private final JavaClasses importedClasses = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.charlespaiva.gateway");

    @Test
    void domainLayerMustNotDependOnOuterLayersOrFrameworks() {
        noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "..application..",
                        "..infrastructure..",
                        "..presentation..",
                        "jakarta.persistence..",
                        "jakarta.ws.rs..",
                        "io.quarkus.."
                )
                .check(importedClasses);
    }

    @Test
    void applicationLayerMustNotDependOnInfrastructureOrPresentation() {
        noClasses()
                .that().resideInAPackage("..application..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "..infrastructure..",
                        "..presentation..",
                        "jakarta.persistence..",
                        "jakarta.ws.rs..",
                        "io.quarkus.."
                )
                .check(importedClasses);
    }
}
