package de.enes.webshop;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The module rules that {@code ApplicationModules.verify()} checks in the Spring variant
 * (see {@code LayeredModuleDetection} there): every direct sub-package of {@code de.enes.webshop} is a
 * module; other modules may only use its base package and the layers {@code model} and {@code service}.
 * The domain modules on the class path are checked as well.
 */
class ModuleBoundariesTest {

    private static final String BASE = "de.enes.webshop";
    private static final List<String> MODULES =
            List.of("customer", "events", "order", "payment", "product", "transport");

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(BASE);

    @Test
    void modulesUseOnlyThePublicApiOfOtherModules() {
        for (String module : MODULES) {
            for (String other : MODULES) {
                if (module.equals(other)) {
                    continue;
                }
                String otherBase = BASE + "." + other;
                noClasses().that().resideInAPackage(BASE + "." + module + "..")
                        .should().dependOnClassesThat(resideInAPackage(otherBase + "..")
                                .and(not(resideInAnyPackage(otherBase, otherBase + ".model..", otherBase + ".service.."))))
                        .as(module + " uses only the public API of " + other)
                        .check(CLASSES);
            }
        }
    }

    @Test
    void modulesHaveNoCycles() {
        slices().matching(BASE + ".(*)..").should().beFreeOfCycles().check(CLASSES);
    }
}
