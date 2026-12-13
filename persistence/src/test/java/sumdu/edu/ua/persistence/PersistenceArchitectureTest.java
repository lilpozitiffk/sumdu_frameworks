package sumdu.edu.ua.persistence;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class PersistenceArchitectureTest {
    static final JavaClasses ALL = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("sumdu.edu.ua");

    @Test
    void repositoriesResideOnlyInPersistence() {
        classes().that().haveSimpleNameEndingWith("Repository")
                .should().resideInAPackage("..persistence..")
                .check(ALL);
    }

    @Test
    void repositoriesImplementCorePorts() {
        classes().that().haveSimpleNameEndingWith("Repository")
                .should().implement(CatalogRepositoryPort.class)
                .orShould().implement(CommentRepositoryPort.class)
                .check(ALL);
    }

    @Test
    void persistenceDoesNotDependOnWeb() {
        noClasses().that().resideInAPackage("..persistence..")
                .should().dependOnClassesThat().resideInAnyPackage("..web..", "jakarta.servlet..")
                .check(ALL);
    }
}
