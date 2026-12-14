package sumdu.edu.ua.core;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class CoreArchitectureTest {
    static final JavaClasses CORE = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("sumdu.edu.ua.core");

    @Test
    void coreDoesNotDependOnServletOrJdbc() {
        noClasses().that().resideInAPackage("..core..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("jakarta.servlet..", "java.sql..", "javax.sql..")
                .because("domain layer must not know about HTTP or JDBC")
                .check(CORE);
    }

    @Test
    void coreDoesNotDependOnJpa() {
        noClasses().that().resideInAPackage("..core..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("jakarta.persistence..", "org.hibernate..")
                .because("JPA entities live in the persistence module")
                .check(CORE);
    }

    @Test
    void coreDoesNotDependOnOuterLayers() {
        noClasses().that().resideInAPackage("..core..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("..persistence..", "..web..")
                .check(CORE);
    }

    @Test
    void portsAreInterfaces() {
        classes().that().resideInAPackage("..core.port..")
                .should().beInterfaces()
                .check(CORE);
    }

    @Test
    void coreClassesHavePublicConstructors() {
        constructors().that().areDeclaredInClassesThat().resideInAPackage("..core..")
                .and().areDeclaredInClassesThat().areNotAnonymousClasses()
                .should().bePublic()
                .check(CORE);
    }
}
