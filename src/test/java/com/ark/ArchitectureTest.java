package com.ark;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import io.micronaut.http.annotation.Controller;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/** Fails the build if code breaks the layer rules described in the README. */
class ArchitectureTest {

    /**
     * Only check classes we wrote. Micronaut generates many classes into our packages
     * ($TenantServiceImpl$Definition, SerdeTenantResponseSerializer, ...); those have no source file
     * under src/main/java. (Gradle runs tests from the project directory.)
     */
    private static final DescribedPredicate<JavaClass> HAND_WRITTEN = DescribedPredicate.describe(
            "hand-written",
            c -> !c.getName().contains("$")
                    && Files.exists(Path.of("src/main/java", c.getName().replace('.', '/') + ".java")));

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.ark");
    }

    @Test
    void layersOnlyCallDownwards() {
        layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .layer("Api").definedBy("com.ark.api..")
                .layer("Application").definedBy("com.ark.application..")
                .layer("Adapter").definedBy("com.ark.adapter..")
                .layer("Domain").definedBy("com.ark.domain..")
                .whereLayer("Api").mayNotBeAccessedByAnyLayer()
                .whereLayer("Application").mayOnlyBeAccessedByLayers("Api")
                .whereLayer("Adapter").mayOnlyBeAccessedByLayers("Application")
                .whereLayer("Domain").mayOnlyBeAccessedByLayers("Api", "Application", "Adapter")
                .check(classes);
    }

    @Test
    void domainIsPlainJava() {
        noClasses().that().resideInAPackage("com.ark.domain..")
                .should().dependOnClassesThat().resideInAnyPackage("io.micronaut..", "jakarta..")
                .check(classes);
    }

    @Test
    void callersUseInterfacesNotImplementations() {
        noClasses().that(HAND_WRITTEN)
                .and().haveSimpleNameNotEndingWith("Impl")
                .should().dependOnClassesThat(simpleNameEndingWith("Impl").and(resideInAPackage("com.ark..")))
                .check(classes);
    }

    // ---- Naming rules (see CLAUDE.md "Objects and naming") ----

    /** Domain records/classes end in BO. Enums (Status, TransactionType, sort fields, ...) are value types and don't. */
    @Test
    void domainModelsEndWithBO() {
        classes().that().resideInAPackage("com.ark.domain..")
                .and(HAND_WRITTEN)
                .and().areNotAssignableTo(Exception.class)
                .and().areNotEnums()
                .should().haveSimpleNameEndingWith("BO")
                .check(classes);
    }

    @Test
    void domainExceptionsEndWithException() {
        classes().that().resideInAPackage("com.ark.domain..")
                .and().areAssignableTo(Exception.class)
                .should().haveSimpleNameEndingWith("Exception")
                .check(classes);
    }

    @Test
    void apiClassesFollowNaming() {
        classes().that().resideInAPackage("com.ark.api..")
                .and(HAND_WRITTEN)
                .should().haveSimpleNameEndingWith("Controller")
                .orShould().haveSimpleNameEndingWith("Request")
                .orShould().haveSimpleNameEndingWith("Response")
                .orShould().haveSimpleNameEndingWith("ApiMapper")
                .orShould().haveSimpleNameEndingWith("ExceptionHandler")
                .orShould().haveSimpleName("ProblemResponses")
                .check(classes);
    }

    @Test
    void controllersAreAnnotatedAndLiveInApi() {
        classes().that(HAND_WRITTEN).and().haveSimpleNameEndingWith("Controller")
                .should().beAnnotatedWith(Controller.class)
                .andShould().resideInAPackage("com.ark.api..")
                .check(classes);
    }

    @Test
    void applicationClassesAreServices() {
        classes().that().resideInAPackage("com.ark.application..")
                .and(HAND_WRITTEN)
                .should().haveSimpleNameEndingWith("Service")
                .orShould().haveSimpleNameEndingWith("ServiceImpl")
                .check(classes);
    }

    /** Feature packages only; shared helpers live in adapter.persistence.common (see below). */
    @Test
    void persistenceClassesFollowNaming() {
        classes().that().resideInAPackage("com.ark.adapter.persistence..")
                .and().resideOutsideOfPackage("com.ark.adapter.persistence.common..")
                .and(HAND_WRITTEN)
                .should().haveSimpleNameEndingWith("PersistenceAdapter")
                .orShould().haveSimpleNameEndingWith("PersistenceAdapterImpl")
                .orShould().haveSimpleNameEndingWith("Entity")
                .orShould().haveSimpleNameEndingWith("JdbcRepository")
                .orShould().haveSimpleNameEndingWith("EntityMapper")
                .check(classes);
    }

    @Test
    void persistenceInternalsArePackagePrivate() {
        classes().that().resideInAPackage("com.ark.adapter.persistence..")
                .and().resideOutsideOfPackage("com.ark.adapter.persistence.common..")
                .and(HAND_WRITTEN)
                .and().haveSimpleNameNotEndingWith("PersistenceAdapter")
                .should().notBePublic()
                .check(classes);
    }

    /** Shared persistence helpers (criteria, SQL errors) are for adapters only. */
    @Test
    void persistenceHelpersStayInAdapter() {
        noClasses().that().resideOutsideOfPackage("com.ark.adapter..")
                .should().dependOnClassesThat().resideInAPackage("com.ark.adapter.persistence.common..")
                .check(classes);
    }

    @Test
    void entitiesAndRepositoriesStayInAdapter() {
        noClasses().that().resideOutsideOfPackage("com.ark.adapter..")
                .should().dependOnClassesThat().haveSimpleNameEndingWith("Entity")
                .orShould().dependOnClassesThat().haveSimpleNameEndingWith("JdbcRepository")
                .check(classes);
    }
}
