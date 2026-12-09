package com.jarsolutions.identity;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import java.util.List;
import java.util.stream.Stream;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;

/**
 * Boundaries between the bounded contexts and between the hexagonal layers, as decided
 * in phase 06. Package patterns use {@code *} for exactly one package segment, so
 * {@code ROOT.*.application..} is the application layer of a context and never an
 * aggregate that happens to be called {@code application}.
 */
@AnalyzeClasses(packages = ArchitectureTest.ROOT, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    static final String ROOT = "com.jarsolutions.identity";

    private static final List<String> CONTEXTS = List.of("directory", "authentication", "issuance");

    @ArchTest
    static final ArchRule topLevelPackagesAreContexts = classes()
            .should().resideInAnyPackage(Stream.concat(
                    Stream.of(ROOT, ROOT + ".common.."),
                    CONTEXTS.stream().map(context -> ROOT + "." + context + ".."))
                    .toArray(String[]::new))
            .because("the code is organized by bounded context, with shared technical code in common");

    @ArchTest
    static final ArchRule domainDependsOnNoOuterLayer = noClasses()
            .that().resideInAPackage(ROOT + ".*.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    ROOT + ".*.application..", ROOT + ".*.infrastructure..")
            .because("dependencies point inwards");

    @ArchTest
    static final ArchRule applicationDependsOnNoInfrastructure = noClasses()
            .that().resideInAPackage(ROOT + ".*.application..")
            .should().dependOnClassesThat().resideInAPackage(ROOT + ".*.infrastructure..")
            .because("dependencies point inwards");

    /*
     * The per-context rules below allow a context without classes, so that one empty
     * context does not stop the others from being checked. A misspelt context still
     * fails topLevelPackagesAreContexts.
     */
    @ArchTest
    static final ArchRule contextsMeetOnlyAtInboundPorts = CompositeArchRule.of(
            CONTEXTS.stream().map(ArchitectureTest::onlyInboundPortsOfOtherContexts).toList());

    @ArchTest
    static final ArchRule onlyInfrastructureCallsOtherContexts = CompositeArchRule.of(
            CONTEXTS.stream().map(ArchitectureTest::otherContextsOnlyFromInfrastructure).toList());

    @ArchTest
    static final ArchRule commonDependsOnNoContext = noClasses()
            .that().resideInAPackage(ROOT + ".common..")
            .should().dependOnClassesThat().resideInAnyPackage(packagesOf(CONTEXTS))
            .because("common is shared technical code, not a second domain");

    private static ArchRule onlyInboundPortsOfOtherContexts(String context) {
        List<String> others = others(context);
        return noClasses()
                .that().resideInAPackage(ROOT + "." + context + "..")
                .should().dependOnClassesThat(resideInAnyPackage(packagesOf(others))
                        .and(not(resideInAnyPackage(others.stream()
                                .map(other -> ROOT + "." + other + ".application.port.in..")
                                .toArray(String[]::new)))))
                .because("a context uses another context only through its inbound ports")
                .allowEmptyShould(true);
    }

    private static ArchRule otherContextsOnlyFromInfrastructure(String context) {
        return noClasses()
                .that().resideInAnyPackage(
                        ROOT + "." + context + ".domain..", ROOT + "." + context + ".application..")
                .should().dependOnClassesThat().resideInAnyPackage(packagesOf(others(context)))
                .because("an adapter translates another context's types into this context's own")
                .allowEmptyShould(true);
    }

    private static List<String> others(String context) {
        return CONTEXTS.stream().filter(other -> !other.equals(context)).toList();
    }

    private static String[] packagesOf(List<String> contexts) {
        return contexts.stream().map(context -> ROOT + "." + context + "..").toArray(String[]::new);
    }
}
