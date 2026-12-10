package com.example.enterprise;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.example.enterprise", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domain_should_not_depend_on_frameworks =
            noClasses()
                    .that().resideInAPackage("..domain..")
                    .and().haveSimpleNameNotEndingWith("Validator")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.springframework..",
                            "jakarta.persistence..",
                            "org.hibernate..",
                            "com.fasterxml.."
                    )
                    .because("Domain layer must stay framework-agnostic; use ports instead");

    @ArchTest
    static final ArchRule application_should_not_depend_on_security_infrastructure =
            noClasses()
                    .that().resideInAPackage("..application..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..infrastructure.security..")
                    .because("Application must use TokenService port, not JwtService directly");

    @ArchTest
    static final ArchRule application_should_not_depend_on_metrics_infrastructure =
            noClasses()
                    .that().resideInAPackage("..application..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..infrastructure.metrics..")
                    .because("Application must use MetricsRecorder port, not ProductMetrics directly");

    @ArchTest
    static final ArchRule controllers_should_be_in_interfaces_rest =
            classes()
                    .that().areAnnotatedWith(RestController.class)
                    .should().resideInAPackage("..interfaces.rest..")
                    .because("All @RestController should be in interfaces.rest package");

    @ArchTest
    static final ArchRule service_impls_should_be_annotated =
            classes()
                    .that().resideInAPackage("..application.service..")
                    .and().haveSimpleNameEndingWith("Impl")
                    .should().beAnnotatedWith(Service.class)
                    .because("Application service implementations must be Spring-managed beans");

    @ArchTest
    static final ArchRule jpa_entities_should_be_in_infrastructure =
            classes()
                    .that().areAnnotatedWith(Entity.class)
                    .should().resideInAPackage("..infrastructure..")
                    .because("JPA entities belong to infrastructure layer");

    @ArchTest
    static final ArchRule layered_architecture_is_respected =
            layeredArchitecture()
                    .consideringOnlyDependenciesInLayers()
                    .layer("Domain").definedBy("..domain..")
                    .layer("Application").definedBy("..application..")
                    .layer("Infrastructure").definedBy("..infrastructure..")
                    .layer("Interfaces").definedBy("..interfaces..")
                    .whereLayer("Interfaces").mayNotBeAccessedByAnyLayer()
                    .whereLayer("Infrastructure").mayOnlyBeAccessedByLayers("Interfaces")
                    .whereLayer("Application").mayOnlyBeAccessedByLayers("Infrastructure", "Interfaces")
                    .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure", "Interfaces");
}
