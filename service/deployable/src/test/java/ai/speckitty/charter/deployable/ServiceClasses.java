package ai.speckitty.charter.deployable;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * The service's production classes, imported for an architecture test class of this module. An import of the whole
 * {@code ai.speckitty.charter} package is the largest object a test run holds: about 190 MB in December 2026, of the
 * 650 MB the test JVM has. So a test class holds it only while its own tests run: it imports in {@code @BeforeAll}
 * and sets its field to {@code null} in {@code @AfterAll}. A {@code static final} field, or a copy kept here, would
 * hold the import until the JVM ends, through every test that follows; that filled the heap, then 512 MB, and failed
 * the run (#859). Each class pays for its own import, a few seconds.
 */
final class ServiceClasses {

    private ServiceClasses() {}

    /**
     * Imports the production classes under {@code ai.speckitty.charter}, tests excluded. Nothing here keeps the
     * import: the caller holds it and lets it go.
     *
     * @return a new import
     */
    static JavaClasses importMain() {
        return new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("ai.speckitty.charter");
    }
}
