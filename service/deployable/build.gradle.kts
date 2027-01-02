plugins {
    id("charter.service-conventions")
    id("charter.hand-written")
}

dependencies {
    implementation(project(":kernel"))
    implementation(project(":packs"))
    implementation(project(":activations"))
    // The profiles slice's edge rings. The slice rules allow an empty selection, so a module missing from this classpath
    // would leave its rings unchecked; HexagonalArchitectureTest fails on that instead.
    implementation(project(":profiles-edge"))
    // The routing slice's domain (ADR-0080), on the same terms: its purity rules need its classes on this classpath.
    implementation(project(":routing"))
    // The routing slice's edge rings, on the same terms.
    implementation(project(":routing-edge"))
    // The missions slice's edge rings, on the same terms.
    implementation(project(":missions-edge"))
    // The asset, skill and references reads' edge rings, on the same terms.
    implementation(project(":artifacts-edge"))
    implementation(project(":web-transport"))
    // The MCP endpoint (ADR-0105).
    implementation(project(":mcp-edge"))
    // pack-validation and pack-doctor (ADR-0075), on the test classpath only: the service runs no pack-validation main
    // code (#554, C-003; ADR-0075's 2026-11-16 amendment).
    // HexagonalArchitectureTest runs PACK_VALIDATION_IS_FRAMEWORK_FREE once per module's package, and each run fails on
    // an empty selection, so a module missing here fails the gate rather than going unchecked. The service never runs pack-doctor.
    testImplementation(project(":pack-validation"))
    testImplementation(project(":pack-doctor"))
    implementation(catalog.lib("spring-boot-starter-webmvc"))
    implementation(catalog.lib("spring-boot-starter-validation"))
    // Health only, over HTTP; everything else stays unexposed (ADR-0041 decision 7).
    implementation(catalog.lib("spring-boot-starter-actuator"))

    // The charter-owned example packs (ADR-0070).
    testImplementation(testFixtures(project(":packs")))
    testImplementation(catalog.lib("spring-boot-starter-test"))
    testImplementation(catalog.lib("spring-boot-webmvc-test"))
    testImplementation(catalog.lib("archunit"))
    testImplementation(platform(catalog.lib("cucumber-bom")))
    testImplementation(catalog.lib("cucumber-java"))
    testImplementation(catalog.lib("cucumber-spring"))
    testImplementation(catalog.lib("cucumber-junit-platform-engine"))
    testImplementation(catalog.lib("junit-platform-suite"))
    testImplementation(catalog.lib("snakeyaml-engine"))
}

/**
 * Points the configuration processor at META-INF/additional-spring-configuration-metadata.json in the sources, the keys
 * read without a record, which it merges into the generated metadata (#230). The file is an input by its relative path,
 * so the compile stays cacheable across checkouts.
 */
abstract class AdditionalMetadataLocation : CommandLineArgumentProvider {
    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE) abstract val metadata: RegularFileProperty

    override fun asArguments(): List<String> = listOf(
        "-Aorg.springframework.boot.configurationprocessor.additionalMetadataLocations=" +
            metadata.get().asFile.parentFile.parentFile.absolutePath,
    )
}

tasks.compileJava {
    options.compilerArgumentProviders.add(objects.newInstance<AdditionalMetadataLocation>().apply {
        metadata.set(layout.projectDirectory.file("src/main/resources/META-INF/additional-spring-configuration-metadata.json"))
    })
}

// The bundled contract the service serves as GET /openapi.yaml (#209): the `contractBundle` variant :contracts
// publishes, which is the bundleContract output and its checksum. The bundle is packaged beside
// ContractDocumentWiring, which loads it; the tests receive both files of the build output, so they compare the
// answer with what the contract build wrote rather than with the packaged copy.
val contractBundle = configurations.dependencyScope("contractBundle")
val contractBundleFiles = configurations.resolvable("contractBundleFiles") {
    extendsFrom(contractBundle.get())
    attributes { attribute(Category.CATEGORY_ATTRIBUTE, objects.named("charter-contract-bundle")) }
}
dependencies {
    "contractBundle"(project(":contracts"))
}

tasks.processResources {
    from(contractBundleFiles) {
        include("charter-openapi.yaml")
        into("ai/speckitty/charter/deployable")
    }
}

/** Hands the bundle and its checksum, as the contract build wrote them, to the test JVM. */
abstract class ContractBundleArguments : CommandLineArgumentProvider {
    @get:InputFiles @get:PathSensitive(PathSensitivity.NAME_ONLY) abstract val files: ConfigurableFileCollection

    override fun asArguments(): List<String> {
        val byName = files.files.associateBy { it.name }
        fun path(name: String) = checkNotNull(byName[name]) { "the contractBundle variant has no $name" }.absolutePath
        return listOf(
            "-Dcharter.test.contract-bundle=${path("charter-openapi.yaml")}",
            "-Dcharter.test.contract-bundle-checksum=${path("charter-openapi.yaml.sha256")}",
        )
    }
}

// The test JVM's heap. Every test class of this module runs in the one JVM. At Gradle's default for a test worker,
// 512 MB, the run filled the heap in December 2026 (#859). The cause was memory held after its use: an ArchUnit import
// kept in a static, and every Spring context kept by the test context cache. Both are released now (ServiceClasses,
// src/test/resources/spring.properties), which leaves the live set under 300 MB. The limit is 650 MB for safety (the
// Operator, 2026-12-23), not to make room: a run that needs more is holding something after its use, so find what
// with a heap dump before this is raised.
tasks.test {
    maxHeapSize = "650m"
}

tasks.test {
    jvmArgumentProviders.add(objects.newInstance<ContractBundleArguments>().apply { files.from(contractBundleFiles) })
}

// The BDD scenarios are part of the contract, so they live beside the OpenAPI document and are put on the
// test classpath from there, under the resource name `scenarios` the suite selects. The OpenAPI document,
// its definitions and the vendored shared components go under `contract/`, where the suite checks every
// response against the schema the contract declares for it. Nothing else of the contract tree is a test
// resource: not the examples, the checker's sources or the lint fixtures. The hypermedia guide goes under `guide/`: its
// relation table is the one source of the relation keys the scenario hook and RelationSetParityTest check (R-03 revised).
tasks.processTestResources {
    val contracts = rootProject.layout.projectDirectory.dir("contracts")
    from(contracts.dir("charter")) { include("scenarios/**") }
    from(rootProject.layout.projectDirectory.dir("docs/development")) {
        include("hypermedia-hateoas.md")
        into("guide")
    }
    from(contracts) {
        include("charter/openapi.yaml", "charter/paths/**", "charter/responses/**", "charter/schemas/**")
        include("charter/parameters/**", "charter/headers/**", "_shared/responses/**", "_shared/schemas/**")
        into("contract")
    }
    // The ActivationConfig corpus (#125), which ActivationConfigConformanceTest runs through the scenario validator.
    from(contracts.dir("offering")) {
        include("corpus/**")
        into("offering")
    }
}

/**
 * Hands the repository root to the test that checks the shipped configuration files (#229): the compose example, its
 * env template and the ignore rules live outside this module, so they are declared as inputs and a change to them
 * reruns the tests.
 */
abstract class ShippedConfigurationArguments : CommandLineArgumentProvider {
    @get:Internal abstract val root: DirectoryProperty
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val files: ConfigurableFileCollection

    /** The tracked paths, which the test scans for an env file or a secret: content, not the index's stat data. */
    @get:Input abstract val trackedFiles: Property<String>

    override fun asArguments(): List<String> = listOf("-Dcharter.test.repo-root=${root.get().asFile.absolutePath}")
}

tasks.test {
    val repository = rootProject.layout.projectDirectory
    jvmArgumentProviders.add(objects.newInstance<ShippedConfigurationArguments>().apply {
        root.set(repository)
        files.from(repository.file("deploy/compose/compose.yaml"), repository.file("deploy/compose/.env.example"))
        files.from(repository.file(".gitignore"))
        // The configuration reference, which ConfigurationReferenceTest holds to the generated metadata (#230).
        files.from(repository.file("docs/guides/configuration-reference.md"))
        // The main sources it scans for ${charter.<key>} placeholders, so a new one reruns it.
        files.from(repository.dir("service").asFileTree.matching {
            include("*/src/main/**/*.java", "*/src/main/**/*.yaml")
        })
        trackedFiles.set(providers.exec {
            commandLine("git", "-C", repository.asFile.absolutePath, "ls-files")
            isIgnoreExitValue = true
        }.standardOutput.asText)
    })
}

// ProfileExamplesEdgeTest checks the contract's examples against the example packs' graph files (ADR-0070): the
// contract directory is a declared input, handed over as charter.contractsDir, so the test never searches for it.
tasks.test {
    // A test that boots the whole service without a root of its own resolves the default root under user.home. Give
    // the test JVM a home of its own, so no test reads, or locks (#349), a developer's real configuration root.
    systemProperty("user.home", layout.buildDirectory.dir("test-home").get().asFile.absolutePath)
    val contracts = rootProject.layout.projectDirectory.dir("contracts/charter")
    inputs.dir(contracts.dir("examples")).withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("contractExamples")
    systemProperty("charter.contractsDir", contracts.asFile.absolutePath)
    // The switch gate's per-operation report (ADR-0059 D1): a declared output, so a run restored from the build cache
    // restores the report with it.
    val switchGateReport = layout.buildDirectory.dir("reports/switch-gate")
    outputs.dir(switchGateReport).withPropertyName("switchGateReport")
    systemProperty("charter.switchGateReport", switchGateReport.get().file("switch-gate.md").asFile.absolutePath)
}

// The service jar carries the repository's licence and NOTICE (the EUPL "or later" grant, the output exception, the MIT
// history and the components) with the MIT text it names, as the pack-doctor jar does.
tasks.named<Jar>("bootJar") {
    from(rootProject.layout.projectDirectory.file("LICENSE")) { into("META-INF") }
    from(rootProject.layout.projectDirectory.file("NOTICE")) { into("META-INF") }
    from(rootProject.layout.projectDirectory.file("LICENSE-MIT")) { into("META-INF") }
}
