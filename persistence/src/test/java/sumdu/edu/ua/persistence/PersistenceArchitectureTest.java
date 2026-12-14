package sumdu.edu.ua.persistence;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.Repository;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.UserRepositoryPort;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class PersistenceArchitectureTest {
    static final JavaClasses ALL = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("sumdu.edu.ua");

    @Test
    void repositoriesAreSpringDataInterfacesInPersistence() {
        classes().that().haveSimpleNameEndingWith("Repository")
                .should().resideInAPackage("..persistence.jpa.repository..")
                .andShould().beInterfaces()
                .andShould().beAssignableTo(Repository.class)
                .check(ALL);
    }

    @Test
    void adaptersImplementCorePorts() {
        classes().that().haveSimpleNameEndingWith("Adapter")
                .should().implement(CatalogRepositoryPort.class)
                .orShould().implement(CommentRepositoryPort.class)
                .orShould().implement(UserRepositoryPort.class)
                .check(ALL);
    }

    @Test
    void entitiesStayInPersistence() {
        classes().that().areAnnotatedWith(Entity.class)
                .should().resideInAPackage("..persistence.jpa.entity..")
                .andShould().haveSimpleNameEndingWith("Entity")
                .check(ALL);
    }

    @Test
    void noPlainJdbcLeft() {
        noClasses().that().resideInAPackage("..persistence..")
                .should().dependOnClassesThat().resideInAnyPackage("java.sql..", "javax.sql..")
                .check(ALL);
    }

    @Test
    void persistenceDoesNotDependOnWeb() {
        noClasses().that().resideInAPackage("..persistence..")
                .should().dependOnClassesThat().resideInAnyPackage("..web..", "jakarta.servlet..")
                .check(ALL);
    }
}
