plugins {
    `maven-publish`
}

// The Maven packages of a release on GitHub Packages (ADR-0103), applied by the root project: the service, pack-doctor and
// both contracts, each the GitHub release's own file. The Java client's is charter.client-java's, since its POM names
// dependencies. The coordinates and the files are those of scripts/release/expected-assets.sh, the one list of what a
// release holds. scripts/release/publish-packages.sh publishes them; without -PreleasedDir there is nothing to publish.
val about = mapOf(
    "charter-service" to ("Charter service" to "The Charter service, an executable jar. It needs Java 25 or later."),
    "pack-doctor" to ("Charter pack-doctor" to "The Charter pack checker, an executable jar. It needs Java 25 or later."),
    "charter-contract" to ("Charter contract" to "The Charter API: its OpenAPI 3.1 document, the contract scenarios " +
        "(classifier scenarios) and the JSON Schema of the activation document (classifier activation-schema)."),
    "packs-contract" to ("Charter packs contract" to
        "The packs contract: which files a Charter Pack holds, their JSON Schemas and the conformance cases."),
)

publishing {
    gitHubPackages(project)
    if (releasedDir.isPresent) {
        val released = publishedVersion.get()
        val list = providers.exec {
            commandLine("bash", file("scripts/release/expected-assets.sh").path, "--packages", released)
        }.standardOutput.asText.get()
        list.lines().filter(String::isNotBlank).map { it.split(" ") }.groupBy { it[0] }
            .filterKeys { it.substringAfter(':') != "charter-client" }
            .forEach { (coordinates, files) ->
                val (group, id) = coordinates.split(":")
                val (title, text) = checkNotNull(about[id]) { "charter.release-packages does not describe $id" }
                publications.register<MavenPublication>(id) {
                    groupId = group
                    artifactId = id
                    version = released
                    files.forEach { (_, name, asset) ->
                        // What follows <artifact id>-<version>: an optional -<classifier>, then .<extension>.
                        val rest = name.removePrefix("$id-$released")
                        artifact(file("${releasedDir.get()}/$asset")) {
                            classifier = rest.substringBefore('.').removePrefix("-").ifEmpty { null }
                            extension = rest.substringAfter('.')
                        }
                    }
                    pom.release(title, text, "EUPL-1.2", "LICENSE", released)
                }
            }
    }
}
