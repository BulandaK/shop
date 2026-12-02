package com.bulanda.shop.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Pilnuje rozdzielenia domen koszyka i zamówień. Gdyby ktoś zaimportował klasę jednej domeny
 * w drugiej, build się wywali — modularność jest sprawdzana automatycznie, a nie tylko "umownie".
 */
@AnalyzeClasses(packages = "com.bulanda.shop", importOptions = ImportOption.DoNotIncludeTests.class)
class ModuleBoundariesTest {

    @ArchTest
    static final ArchRule orderDoesNotDependOnCart = noClasses()
            .that().resideInAPackage("..shop.order..")
            .should().dependOnClassesThat().resideInAPackage("..shop.cart..");

    @ArchTest
    static final ArchRule cartDoesNotDependOnOrder = noClasses()
            .that().resideInAPackage("..shop.cart..")
            .should().dependOnClassesThat().resideInAPackage("..shop.order..");

    @ArchTest
    static final ArchRule contractsDependOnNothingInTheApp = noClasses()
            .that().resideInAPackage("..shop.contracts..")
            .should().dependOnClassesThat().resideInAnyPackage("..shop.cart..", "..shop.order..", "org.springframework..");

    @ArchTest
    static final ArchRule orderDomainIsFrameworkFree = noClasses()
            .that().resideInAPackage("..shop.order.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "..order.application..", "..order.infrastructure..", "..order.api..");

    @ArchTest
    static final ArchRule orderApplicationDoesNotKnowAdapters = noClasses()
            .that().resideInAPackage("..shop.order.application..")
            .should().dependOnClassesThat().resideInAnyPackage("..order.infrastructure..", "..order.api..");
}
