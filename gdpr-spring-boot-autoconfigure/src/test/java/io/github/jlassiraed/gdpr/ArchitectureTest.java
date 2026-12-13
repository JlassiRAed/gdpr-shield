package io.github.jlassiraed.gdpr;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * The hexagonal rules of archi.md. Every module is split into domain, port and application, and
 * this module is the only one that sees every other: a module missing from its dependencies is not
 * checked.
 */
@AnalyzeClasses(packages = "io.github.jlassiraed.gdpr", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String CORE = "..gdpr.core..";
    private static final String CRYPTO = "..gdpr.crypto..";
    private static final String PROVIDER = "..gdpr.provider..";
    private static final String ADAPTER = "..gdpr.adapter..";
    private static final String SECURITY = "..gdpr.security..";
    private static final String FACADE = "..gdpr.core.facade..";

    // Layers, in every module

    @ArchTest
    static final ArchRule domainDependsOnNothingElse = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("..port..", "..application..");

    @ArchTest
    static final ArchRule portsDoNotKnowTheirImplementations = noClasses()
            .that().resideInAPackage("..port..")
            .should().dependOnClassesThat().resideInAPackage("..application..");

    @ArchTest
    static final ArchRule portsExposeOnlyTheJdkAndTheDomain = classes()
            .that().resideInAPackage("..core..port..")
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("java..", "..core..domain..", "..core..port..", "io.github.jlassiraed.gdpr.core");

    // Between modules

    @ArchTest
    static final ArchRule coreDependsOnlyOnTheJdk = classes()
            .that().resideInAPackage(CORE)
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", CORE);

    @ArchTest
    static final ArchRule otherModulesUseOnlyPortsAndDomainOfTheCore = noClasses()
            .that().resideInAnyPackage(CRYPTO, PROVIDER, ADAPTER, SECURITY)
            .should().dependOnClassesThat()
            .resideInAnyPackage("..gdpr.core..application..", "..gdpr.core.shared..");

    @ArchTest
    static final ArchRule cryptoDoesNotDependOnOtherTechnologies = noClasses()
            .that().resideInAPackage(CRYPTO)
            .should().dependOnClassesThat().resideInAnyPackage(PROVIDER, ADAPTER, SECURITY);

    @ArchTest
    static final ArchRule providersDoNotDependOnOtherTechnologies = noClasses()
            .that().resideInAPackage(PROVIDER)
            .should().dependOnClassesThat().resideInAnyPackage(CRYPTO, ADAPTER, SECURITY);

    @ArchTest
    static final ArchRule adaptersDoNotDependOnOtherTechnologies = noClasses()
            .that().resideInAPackage(ADAPTER)
            .should().dependOnClassesThat().resideInAnyPackage(CRYPTO, PROVIDER, SECURITY);

    @ArchTest
    static final ArchRule securityDoesNotDependOnOtherTechnologies = noClasses()
            .that().resideInAPackage(SECURITY)
            .should().dependOnClassesThat().resideInAnyPackage(CRYPTO, PROVIDER, ADAPTER);

    @ArchTest
    static final ArchRule adaptersAreIndependent =
            slices().matching("..gdpr.adapter.(*)..").should().notDependOnEachOther();

    @ArchTest
    static final ArchRule providersAreIndependent =
            slices().matching("..gdpr.provider.(*)..").should().notDependOnEachOther();

    @ArchTest
    static final ArchRule conceptsHaveNoCycle =
            slices().matching("..gdpr.core.(*)..").should().beFreeOfCycles();

    // Inside the core

    // A use case reaches another concept through its ports; only the facade assembles use cases.
    @ArchTest
    static final ArchRule useCasesOfAConceptDoNotUseThoseOfAnother = slices()
            .matching("..gdpr.core.(*).application..")
            .should().notDependOnEachOther()
            .ignoreDependency(resideInAPackage(FACADE), DescribedPredicate.alwaysTrue());

    // Reflective walks are use case logic: the domain keeps values, rules and annotations.
    @ArchTest
    static final ArchRule domainUsesNoReflection = noClasses()
            .that().resideInAPackage("..gdpr.core..domain..")
            .should().dependOnClassesThat().resideInAPackage("java.lang.reflect..");

    @ArchTest
    static final ArchRule protectionPortsIgnoreOtherConcepts = noClasses()
            .that().resideInAPackage("..gdpr.core.protection.port..")
            .should().dependOnClassesThat().resideInAnyPackage("..gdpr.core.erasure..", "..gdpr.core.export..");
}
