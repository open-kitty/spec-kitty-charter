import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory

// The release tags and the git probes of the packs contract's CHANGELOG check (contracts/build.gradle.kts, #663).
// checkContractCompatibility runs its own probes inside its task action.

/** The one release line, `v<version>` (ADR-0103). A digit follows the `v`, so no other tag is taken for a release. */
private const val RELEASE_TAGS = "v[0-9]*"

/** The tags that released the charter contract: the release line's, and its own line's, which ended at 0.2.0-rc.13. */
val CHARTER_RELEASE_TAGS = arrayOf(RELEASE_TAGS, "contract-charter-v*")

/** The tags that released the packs contract: the release line's, and its own line's, which ended at 0.1.0-rc.8. */
val PACKS_RELEASE_TAGS = arrayOf(RELEASE_TAGS, "contract-packs-v*")

/**
 * The tags matching one of [patterns] that are merged into HEAD (`git tag --merged HEAD --list <pattern>...`), in git's
 * order. A git failure fails the build: an empty list would let the tag rule pass unchecked.
 */
fun Project.tagsMerged(vararg patterns: String): Provider<List<String>> =
    git(providers, rootDir.absolutePath, "tag", "--merged", "HEAD", "--list", *patterns)
        .map { out -> out.lineSequence().map(String::trim).filter(String::isNotEmpty).toList() }

/**
 * Whether this checkout is a shallow clone, in which a release tag or its history may be missing. A git failure (not
 * a git repository) fails the build.
 */
fun Project.shallowClone(): Provider<Boolean> =
    git(providers, rootDir.absolutePath, "rev-parse", "--is-shallow-repository").map { it.trim() != "false" }

/** The standard output of `git -C <root> <args>`, failing the build with git's message when git exits non-zero. */
private fun git(providers: ProviderFactory, root: String, vararg args: String): Provider<String> {
    val run = providers.exec {
        commandLine(listOf("git", "-C", root) + args)
        isIgnoreExitValue = true
    }
    return run.result.zip(run.standardOutput.asText) { result, out -> result.exitValue to out }
        .zip(run.standardError.asText) { (code, out), err ->
            if (code != 0) {
                throw GradleException("Cannot read the git history of $root (git ${args.joinToString(" ")}):\n$err")
            }
            out
        }
}
