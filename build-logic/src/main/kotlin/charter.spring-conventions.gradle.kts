// Modules that use Spring (inbound adapters and the service wiring). Versions come from the Spring Boot BOM.
plugins {
    id("charter.java-base")
}

dependencies {
    val bom = platform(catalog.lib("spring-boot-bom"))
    implementation(bom)
    testImplementation(bom)
    annotationProcessor(bom)
    // Every @ConfigurationProperties record gets generated metadata, which the configuration reference is checked
    // against (ConfigurationReferenceTest, #230). A module without one writes none.
    annotationProcessor(catalog.lib("spring-boot-configuration-processor"))
}

tasks.named<JavaCompile>("compileJava") {
    // The one javac lint category off, and only where the processor runs: with it on the annotation path, `processing`
    // reports that no processor claimed @Bean, @NullMarked and the like, which says nothing about the code (Operator,
    // 2027-01-01; service-build.md, "Exceptions to a gate"). javac removes a category named with `-` whatever the
    // order of the -Xlint options, so this holds beside charter.hand-written's -Xlint:all.
    options.compilerArgs.add("-Xlint:-processing")
}
