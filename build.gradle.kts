// Root project: aggregation only. Module builds live under service/, conventions under build-logic/.
plugins {
    // Every project's version, from the contract's info.version (ADR-0103).
    id("charter.one-version")
    // The Maven packages of a release on GitHub Packages (ADR-0103).
    id("charter.release-packages")
}

tasks.register("verifyAll") {
    group = "verification"
    description = "Runs every module's check, including the contract validation and the example-pack round-trip."
    dependsOn(subprojects.map { "${it.path}:check" })
    // The convention plugins' own tests, the contract normalizer's among them.
    dependsOn(gradle.includedBuild("build-logic").task(":check"))
}

// The modules under the mutation floor, as the build sees them (#388): every project that applies
// charter.mutation-conventions, each with its floor groups (#461), so the summary can name a group whose shard wrote no
// report. mutation-testing.yml runs this beside pitest and gives the file to the summary script.
val mutationModuleDirs = objects.listProperty<String>()
subprojects {
    pluginManager.withPlugin("charter.mutation-conventions") {
        val dir = projectDir.relativeTo(rootDir).invariantSeparatorsPath
        val floors = extensions.getByType<MutationFloorsExtension>()
        mutationModuleDirs.add(provider { (listOf(dir) + floors.groups.names).joinToString("\t") })
    }
}
tasks.register<WriteMutationModules>("mutationModules") {
    group = "verification"
    description = "Lists the modules under the mutation floor, for mutation-testing.yml's summary (#388)."
    modules = mutationModuleDirs
    output = layout.buildDirectory.file("reports/mutation-floors/modules.txt")
}

// Mutation testing runs only in mutation-testing.yml, never in verifyAll or a module's check (ADR-0060, #387): any invocation
// whose graph has a gate reaching pitest or checkMutationFloors, through dependencies or finalizers however indirectly,
// fails before it runs.
gradle.taskGraph.whenReady {
    val graph = this
    val byPath = allTasks.associateBy { it.path }
    MutationIsolation.violation(byPath.keys) { path ->
        byPath[path]?.let { task ->
            (graph.getDependencies(task) + task.finalizedBy.getDependencies(task)).map { it.path }
        }.orEmpty()
    }?.let { throw GradleException(it) }
}
