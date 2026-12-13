package sumdu.edu.ua.web;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class WebArchitectureTest {
    private static JavaClasses classes;

    @BeforeAll
    static void load() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("sumdu.edu.ua");
    }

    @Test
    void webDoesNotDependOnPersistence() {
        noClasses().that().resideInAPackage("..web..")
                .should().dependOnClassesThat().resideInAPackage("..persistence..")
                .check(classes);
    }

    @Test
    void controllersLiveOnlyInWebHttp() {
        classes().that().haveSimpleNameEndingWith("Controller")
                .should().resideInAPackage("..web.http..")
                .check(classes);
    }

    @Test
    void javalinIsUsedOnlyInWeb() {
        noClasses().that().resideInAnyPackage("..core..", "..persistence..")
                .should().dependOnClassesThat().resideInAPackage("io.javalin..")
                .check(classes);
    }
}
