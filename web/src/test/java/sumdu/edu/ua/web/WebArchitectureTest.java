package sumdu.edu.ua.web;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServlet;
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
    void servletsLiveOnlyInWebHttp() {
        classes().that().areAssignableTo(HttpServlet.class)
                .should().resideInAPackage("..web.http..")
                .check(classes);
    }

    @Test
    void servletNamesEndWithServlet() {
        classes().that().areAssignableTo(HttpServlet.class)
                .should().haveSimpleNameEndingWith("Servlet")
                .check(classes);
    }

    @Test
    void filtersLiveOnlyInWeb() {
        classes().that().implement(Filter.class)
                .should().resideInAPackage("..web..")
                .check(classes);
    }

    @Test
    void coreIsFreeOfSpring() {
        noClasses().that().resideInAPackage("..core..")
                .should().dependOnClassesThat().resideInAPackage("org.springframework..")
                .check(classes);
    }
}
