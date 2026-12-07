package io.github.infinityinside.roombooking;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.web.bind.annotation.RestController;

/** Rules about how the code is organized. They run like tests, on the compiled production classes. */
@AnalyzeClasses(packages = "io.github.infinityinside.roombooking", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTests {

    /** Every top-level package (with its subpackages) is one feature; features must not depend on each other in a circle. */
    @ArchTest
    static final ArchRule featuresAreFreeOfCycles =
            slices().matching("io.github.infinityinside.roombooking.(*)..").should().beFreeOfCycles();

    /** Controllers are entry points for Spring only; no other code should call them. */
    @ArchTest
    static final ArchRule controllersArePackagePrivate =
            classes().that().areAnnotatedWith(RestController.class).should().notBePublic();

    /** The domain model knows nothing about HTTP or the generated API types. */
    @ArchTest
    static final ArchRule entitiesDoNotDependOnTheWebLayer =
            noClasses().that().areAnnotatedWith(Entity.class)
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework.web..", "io.github.infinityinside.roombooking.api..");

    /** Services work with entities and their own records; mapping to API DTOs happens in controllers and mappers. */
    @ArchTest
    static final ArchRule servicesDoNotUseApiTypes =
            noClasses().that().haveSimpleNameEndingWith("Service")
                    .should().dependOnClassesThat().resideInAPackage("io.github.infinityinside.roombooking.api..");
}