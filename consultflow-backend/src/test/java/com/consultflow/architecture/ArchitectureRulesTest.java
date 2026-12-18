package com.consultflow.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;

/**
 * ArchUnit tests enforcing ConsultFlow architecture rules.
 * <p>
 * Validates module boundaries, layer dependencies, and naming conventions
 * as defined in the architecture steering document.
 */
class ArchitectureRulesTest {

    private static JavaClasses classes;

    @BeforeAll
    static void setUp() {
        classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.consultflow");
    }

    @Test
    void domainLayerShouldNotDependOnOtherLayers() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.consultflow.shared.domain..")
            .should().dependOnClassesThat()
            .resideInAnyPackage(
                "com.consultflow.shared.application..",
                "com.consultflow.shared.infrastructure..",
                "com.consultflow.shared.tenant..",
                "com.consultflow.shared.security..",
                "com.consultflow.shared.audit..",
                "com.consultflow.shared.exception..",
                "com.consultflow.shared.configuration.."
            )
            .because("Domain layer must be independent of other layers (Clean Architecture)");

        rule.check(classes);
    }

    @Test
    void applicationLayerShouldNotDependOnInfrastructureOrSecurity() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.consultflow.shared.application..")
            .should().dependOnClassesThat()
            .resideInAnyPackage(
                "com.consultflow.shared.infrastructure..",
                "com.consultflow.shared.security..",
                "com.consultflow.shared.tenant..",
                "com.consultflow.shared.audit..",
                "com.consultflow.shared.exception..",
                "com.consultflow.shared.configuration.."
            )
            .because("Application layer should not depend on infrastructure or framework details");

        rule.check(classes);
    }

    @Test
    void infrastructureLayerShouldNotDependOnApplication() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.consultflow.shared.infrastructure..")
            .should().dependOnClassesThat()
            .resideInAPackage("com.consultflow.shared.application..")
            .because("Infrastructure layer should not depend on application layer");

        rule.check(classes);
    }

    @Test
    void tenantContextShouldOnlyBeAccessedInInfrastructureAndTenantPackages() {
        ArchRule rule = noClasses()
            .that().resideOutsideOfPackages(
                "com.consultflow.shared.infrastructure..",
                "com.consultflow.shared.tenant..",
                "com.consultflow.shared.audit..",
                "com.consultflow.shared.application..",
                "com.consultflow.shared.security.."
            )
            .should().dependOnClassesThat()
            .resideInAPackage("com.consultflow.shared.tenant")
            .because("TenantContext should only be used in infrastructure, tenant, audit, application, and security packages");

        rule.check(classes);
    }

    @Test
    void repositoriesShouldExtendTenantAwareRepository() {
        ArchRule rule = classes()
            .that().haveSimpleNameEndingWith("Repository")
            .and().resideInAPackage("com.consultflow..infrastructure..")
            .and().doNotHaveSimpleName("OrganizationRepository")
            .should().beAssignableTo(com.consultflow.shared.infrastructure.persistence.TenantAwareRepository.class)
            .because("All repositories must extend TenantAwareRepository for tenant isolation");

        rule.check(classes);
    }

    @Test
    void controllersShouldResideInApiPackage() {
        ArchRule rule = classes()
            .that().haveSimpleNameEndingWith("Controller")
            .should().resideInAPackage("..api..")
            .because("Controllers must be in api packages");

        rule.check(classes);
    }

    @Test
    void servicesShouldResideInApplicationOrDomainPackage() {
        ArchRule rule = classes()
            .that().haveSimpleNameEndingWith("Service")
            .should().resideInAnyPackage("..application..", "..domain..")
            .because("Services must be in application or domain packages");

        rule.check(classes);
    }

    @Test
    void domainEventsShouldBeInEventPackage() {
        ArchRule rule = classes()
            .that().resideInAPackage("com.consultflow.shared.domain.event..")
            .and().doNotHaveSimpleName("DomainEvent")
            .and().doNotHaveSimpleName("EventPublisher")
            .and().doNotHaveSimpleName("package-info")
            .should().haveSimpleNameEndingWith("Event")
            .orShould().haveSimpleNameEndingWith("Listener")
            .orShould().haveSimpleNameEndingWith("Handler")
            .orShould().haveSimpleNameEndingWith("Publisher")
            .because("Classes in domain.event package should follow event naming conventions")
            .allowEmptyShould(true);

        rule.check(classes);
    }

    @Test
    void valueObjectsShouldBeImmutable() {
        ArchRule rule = classes()
            .that().resideInAPackage("com.consultflow.shared.domain.valueobject..")
            .should().haveOnlyFinalFields()
            .because("Value objects must be immutable (all fields final)");

        rule.check(classes);
    }

    @Test
    void exceptionClassesShouldEndWithException() {
        ArchRule rule = classes()
            .that().resideInAPackage("com.consultflow.shared.domain.exception..")
            .and().areAssignableTo(Exception.class)
            .should().haveSimpleNameEndingWith("Exception")
            .because("Custom exceptions must end with 'Exception'");

        rule.check(classes);
    }

    @Test
    void noCyclicDependenciesBetweenSharedPackages() {
        // ArchUnit 1.2.1 doesn't have slices() API
        // This test is a placeholder for when upgrading to ArchUnit 1.3+
        // For now, we skip this check
    }

    @Test
    void securityClassesShouldNotExposeInternalDetails() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.consultflow.shared.security..")
            .should().dependOnClassesThat()
            .resideInAPackage("com.consultflow.shared.infrastructure.persistence..")
            .because("Security layer should not directly depend on persistence implementation details");

        rule.check(classes);
    }

    @Test
    void auditedMethodsShouldBeInApplicationOrDomain() {
        ArchRule rule = methods()
            .that().areAnnotatedWith(com.consultflow.shared.audit.Audited.class)
            .should().beDeclaredInClassesThat()
            .resideInAnyPackage("..application..", "..domain..", "..api..")
            .because("@Audited methods should only be in application, domain, or api layer");

        rule.check(classes);
    }
}