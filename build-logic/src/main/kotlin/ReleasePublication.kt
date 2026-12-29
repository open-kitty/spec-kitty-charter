import org.gradle.api.Project
import org.gradle.api.artifacts.repositories.PasswordCredentials
import org.gradle.api.provider.Provider
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPom
import org.gradle.kotlin.dsl.credentials

// What the Maven publications of a release share (charter.release-packages, charter.client-java; ADR-0103).

/** `-PreleasedDir`: the directory with the files of the GitHub release, which are published as they are. */
val Project.releasedDir: Provider<String> get() = providers.gradleProperty("releasedDir")

/** `-PreleasedVersion`: that release's version; without it, this build's. */
val Project.publishedVersion: Provider<String>
    get() = providers.gradleProperty("releasedVersion").orElse(provider { version.toString() })

/** The POM of a publication: who made it, its licence, and the release's tag. */
fun MavenPom.release(title: String, about: String, licence: String, licenceFile: String, version: String) {
    val home = "https://github.com/open-kitty/spec-kitty-charter"
    name.set(title)
    description.set(about)
    url.set(home)
    organization {
        name.set("Open Kitty Community")
        url.set("https://github.com/open-kitty")
    }
    licenses {
        license {
            name.set(licence)
            url.set("$home/blob/main/$licenceFile")
            distribution.set("repo")
        }
    }
    scm {
        url.set(home)
        connection.set("scm:git:$home.git")
        developerConnection.set("scm:git:$home.git")
        tag.set("v$version")
    }
}

/**
 * GitHub Packages, the Maven registry of this repository. Its credentials (GitHubPackagesUsername,
 * GitHubPackagesPassword) are read only when a publish to it runs. `-PpackageRegistry` names another registry; the
 * release rehearsal publishes to a `file://` directory, which takes no credentials.
 */
fun PublishingExtension.gitHubPackages(project: Project) {
    val registry = project.providers.gradleProperty("packageRegistry")
        .getOrElse("https://maven.pkg.github.com/open-kitty/spec-kitty-charter")
    repositories.maven {
        name = "GitHubPackages"
        setUrl(registry)
        if (!registry.startsWith("file:")) credentials(PasswordCredentials::class)
    }
}
