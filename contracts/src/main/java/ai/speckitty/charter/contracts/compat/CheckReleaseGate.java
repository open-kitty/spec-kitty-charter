package ai.speckitty.charter.contracts.compat;

import ai.speckitty.charter.contracts.compat.ReleaseGate.Decision;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.exceptions.YamlEngineException;

/**
 * The command line of {@link ReleaseGate}, run by the Gradle task {@code checkContractCompatibility}:
 * {@code CheckReleaseGate <openapi.yaml> <CHANGELOG.md> (--git <merged-tags> <head-tags> | --no-git)}, each tags
 * file holding one tag per line: the tags merged into HEAD, and those that point at HEAD. On success it prints the decision as its first line ({@code COMPARE <tag>}, {@code NONE} or
 * {@code SKIPPED}) and the message as its second, and exits 0; it exits 1 with the message when the gate refuses,
 * and 2 when an input cannot be read.
 *
 * <p>{@code CheckReleaseGate --baseline <openapi.yaml> <tag>} checks the contract archived at a baseline tag
 * ({@link ReleaseGate#baselineRefusal}): it prints {@code BASELINE <version>} and exits 0, or prints the refusal
 * and exits 1.
 *
 * <p>{@code CheckReleaseGate --release <openapi.yaml> <CHANGELOG.md> <packs-CHANGELOG.md> <tag> <changes-dir>} checks a
 * tag {@code v<version>} pushed to publish a release or a release candidate ({@code X.Y.Z-<pre>}, operator ruling R1;
 * {@link ReleaseGate#releaseRefusal}): it prints {@code RELEASE <version>} and exits 0, or prints the refusal and exits
 * 1. It also refuses while a fragment is left unassembled in the changelog fragments directory
 * ({@link ChangelogFragments}, ADR-0047). The Gradle task {@code checkReleaseTag} runs it.
 *
 * <p>{@code CheckReleaseGate --packs-changelog <openapi.yaml> <CHANGELOG.md> (<merged-tags> | --no-git)} checks the packs
 * contract's CHANGELOG on every build ({@link ReleaseGate#packsChangelogRefusal(String, String, Set)}), given the release
 * tags merged into HEAD, one per line: it prints a {@code PACKS} line and exits 0, or prints the refusal and exits 1.
 * The Gradle task {@code checkPacksChangelog}, part of {@code check}, runs it. {@code --no-git} leaves out the tag rule,
 * for {@code -PcontractBaseline=none} outside CI.
 *
 * <p>{@code CheckReleaseGate --previous-breaking <openapi.yaml> <CHANGELOG.md> <merged-tags>} prints
 * {@code PREVIOUS_BREAKING <tag>} when the version is a breaking bump (a major bump, or a minor bump while the major
 * is 0) over a release whose tag is merged ({@link ReleaseGate#previousBreakingBaseline}), else {@code NONE}; it exits
 * 0, or 2 when an input cannot be read.
 */
public final class CheckReleaseGate {

    private static final String USAGE =
            "usage: CheckReleaseGate <openapi.yaml> <CHANGELOG.md> (--git <merged-tags> <head-tags> | --no-git)"
                    + " | CheckReleaseGate --baseline <openapi.yaml> <tag>"
                    + " | CheckReleaseGate --release <openapi.yaml> <CHANGELOG.md> <packs-CHANGELOG.md> <tag> <changes-dir>"
                    + " | CheckReleaseGate --packs-changelog <openapi.yaml> <CHANGELOG.md> (<merged-tags> | --no-git)"
                    + " | CheckReleaseGate --previous-breaking <openapi.yaml> <CHANGELOG.md> <merged-tags>";

    private CheckReleaseGate() {}

    /**
     * Runs the gate over the files the arguments name and exits with the code the class describes.
     *
     * @param args the arguments the class describes
     */
    public static void main(String[] args) {
        int code = run(List.of(args), System.out);
        if (code != 0) {
            System.exit(code);
        }
    }

    static int run(List<String> args, PrintStream out) {
        OptionalInt flagged = flagMode(args, out);
        if (flagged.isPresent()) {
            return flagged.getAsInt();
        }
        boolean noGit = args.size() == 3 && "--no-git".equals(args.get(2));
        boolean tags = args.size() == 5 && "--git".equals(args.get(2));
        if (!noGit && !tags) {
            out.println(USAGE);
            return 2;
        }
        return compare(args, tags, out);
    }

    /** The modes named by a leading flag; empty when the arguments name none, which leaves the default mode. */
    private static OptionalInt flagMode(List<String> args, PrintStream out) {
        if (args.size() == 4 && "--previous-breaking".equals(args.get(0))) {
            return OptionalInt.of(previousBreaking(args, out));
        }
        if (args.size() == 6 && "--release".equals(args.get(0))) {
            return OptionalInt.of(release(args, out));
        }
        if (args.size() == 4 && "--packs-changelog".equals(args.get(0))) {
            @Nullable Path merged = "--no-git".equals(args.get(3)) ? null : Path.of(args.get(3));
            return OptionalInt.of(packsChangelog(Path.of(args.get(1)), Path.of(args.get(2)), merged, out));
        }
        if (args.size() == 3 && "--baseline".equals(args.get(0))) {
            return OptionalInt.of(baseline(Path.of(args.get(1)), args.get(2), out));
        }
        return OptionalInt.empty();
    }

    /** The default mode: which tag to compare against, from the files and, with {@code --git}, the tag lists. */
    private static int compare(List<String> args, boolean tags, PrintStream out) {
        String infoVersion;
        String changelog;
        Set<String> merged = Set.of();
        Set<String> atHead = Set.of();
        try {
            infoVersion = infoVersion(Path.of(args.get(0)));
            changelog = Files.readString(Path.of(args.get(1)));
            if (tags) {
                merged = tags(Path.of(args.get(3)));
                atHead = tags(Path.of(args.get(4)));
            }
        } catch (IOException | YamlEngineException | IllegalArgumentException e) {
            out.println("Cannot read the release gate's inputs: " + e.getMessage());
            return 2;
        }
        Decision decision = tags
                ? ReleaseGate.decide(infoVersion, changelog, merged, atHead)
                : ReleaseGate.decideWithoutGit(infoVersion, changelog);
        return report(decision, out);
    }

    private static int report(Decision decision, PrintStream out) {
        switch (decision) {
            case Decision.Compare compare -> out.println("COMPARE " + compare.tag());
            case Decision.NoBaseline none -> out.println("NONE");
            case Decision.Skipped skipped -> out.println("SKIPPED");
            case Decision.Refused refused -> {
                out.println(refused.message());
                return 1;
            }
        }
        out.println(decision.message());
        return 0;
    }

    private static int previousBreaking(List<String> args, PrintStream out) {
        try {
            Optional<String> tag = ReleaseGate.previousBreakingBaseline(
                    infoVersion(Path.of(args.get(1))),
                    Files.readString(Path.of(args.get(2))),
                    tags(Path.of(args.get(3))));
            out.println(tag.map(t -> "PREVIOUS_BREAKING " + t).orElse("NONE"));
            return 0;
        } catch (IOException | YamlEngineException | IllegalArgumentException e) {
            out.println("Cannot read the release gate's inputs: " + e.getMessage());
            return 2;
        }
    }

    private static int baseline(Path openapi, String tag, PrintStream out) {
        String version;
        try {
            version = infoVersion(openapi);
        } catch (IOException | YamlEngineException | IllegalArgumentException e) {
            out.println("Cannot read the release gate's inputs: " + e.getMessage());
            return 2;
        }
        Optional<Decision.Refused> refused = ReleaseGate.baselineRefusal(tag, version);
        if (refused.isPresent()) {
            out.println(refused.get().message());
            return 1;
        }
        out.println("BASELINE " + version);
        return 0;
    }

    private static int release(List<String> args, PrintStream out) {
        String tag = args.get(4);
        String version;
        String log;
        String packsLog;
        List<String> pending;
        try {
            version = infoVersion(Path.of(args.get(1)));
            log = Files.readString(Path.of(args.get(2)));
            packsLog = Files.readString(Path.of(args.get(3)));
            pending = ChangelogFragments.pending(Path.of(args.get(5)));
        } catch (IOException | YamlEngineException | IllegalArgumentException e) {
            out.println("Cannot read the release gate's inputs: " + e.getMessage());
            return 2;
        }
        // The release refusal first: an unreleased tag is refused as unreleased, whatever fragments are left.
        Optional<Decision.Refused> refused = ReleaseGate.releaseRefusal(tag, version, log, packsLog);
        if (refused.isPresent()) {
            out.println(refused.get().message());
            return 1;
        }
        if (!pending.isEmpty()) {
            out.println(pending.size() + (pending.size() == 1 ? " changelog fragment is" : " changelog fragments are")
                    + " not assembled into the CHANGELOG: " + String.join(", ", pending)
                    + ". Run ./gradlew :contracts:assembleContractChangelog in the release pull request.");
            return 1;
        }
        out.println("RELEASE " + version);
        // A release candidate has a pre-release suffix, a release none.
        out.println("The tag " + tag + ", info.version and the top heading of both contract CHANGELOGs name "
                + (version.contains("-") ? "release candidate " : "release ") + version + ".");
        return 0;
    }

    /** Without a tags file ({@code --no-git}), only the rules that read no tag run. */
    private static int packsChangelog(Path openapi, Path changelog, @Nullable Path mergedTags, PrintStream out) {
        Optional<Decision.Refused> refused;
        try {
            String version = infoVersion(openapi);
            String log = Files.readString(changelog);
            refused = mergedTags == null
                    ? ReleaseGate.packsChangelogRefusal(version, log)
                    : ReleaseGate.packsChangelogRefusal(version, log, tags(mergedTags));
        } catch (IOException | YamlEngineException | IllegalArgumentException e) {
            out.println("Cannot read the release gate's inputs: " + e.getMessage());
            return 2;
        }
        if (refused.isPresent()) {
            out.println(refused.get().message());
            return 1;
        }
        out.println("PACKS " + ReleaseGate.PACKS_CHANGELOG + " passes the heading, version, order and Breaking rules.");
        return 0;
    }

    private static Set<String> tags(Path file) throws IOException {
        return Files.readAllLines(file).stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** The {@code info.version} of an OpenAPI document, which must be a string. */
    private static String infoVersion(Path openapi) throws IOException {
        try (InputStream in = Files.newInputStream(openapi)) {
            Object document =
                    new Load(LoadSettings.builder().setLabel(openapi.toString()).build()).loadFromInputStream(in);
            Object version = document instanceof Map<?, ?> root && root.get("info") instanceof Map<?, ?> info
                    ? info.get("version")
                    : null;
            return asString(version, openapi);
        }
    }

    private static String asString(@Nullable Object version, Path openapi) {
        if (version instanceof String text) {
            return text;
        }
        throw new IllegalArgumentException(openapi + " has no string info.version"
                + (version == null ? "" : " (found the YAML value " + version + "; quote it)"));
    }
}
