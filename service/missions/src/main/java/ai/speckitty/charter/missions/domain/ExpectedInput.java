package ai.speckitty.charter.missions.domain;

import ai.speckitty.charter.kernel.validation.Constraints;
import ai.speckitty.charter.kernel.validation.ModularRuleset;
import java.util.Objects;
import java.util.Optional;

/**
 * An artifact a step needs before it runs: one of its preconditions, checked where its base says (ADR-0044, ruling Q2;
 * ADR-0106). It has no class and no template: those describe what a step produces.
 *
 * @param artifactKey the opaque dotted key, kept verbatim
 * @param pathPattern a glob that starts at {@code base}, not a pack file
 * @param base where the path starts; empty means the mission's own directory (ADR-0106)
 * @param blocking whether a missing input blocks the step
 */
public record ExpectedInput(String artifactKey, String pathPattern, Optional<ArtifactBase> base, boolean blocking) {

    private static final ModularRuleset<String> KEY_RULES = ModularRuleset.<String>emptyRules()
            .must(Constraints.of(
                    "An expected input's key is dotted: a letter-first segment, then at least one more.",
                    ExpectedArtifact::isDottedKey));
    private static final ModularRuleset<String> PATH_RULES = ModularRuleset.<String>emptyRules()
            .must(Constraints.of(
                    "An expected input's path pattern is relative and stays under its base.",
                    ExpectedArtifact::isRelativeInside));

    /**
     * Checks every component.
     *
     * @param artifactKey the key
     * @param pathPattern the glob
     * @param base where it starts, possibly empty
     * @param blocking whether it blocks
     * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when the key is not dotted or the path
     *     is absolute or climbs out
     */
    public ExpectedInput {
        KEY_RULES.guard(Objects.requireNonNull(artifactKey, "artifactKey"));
        PATH_RULES.guard(Objects.requireNonNull(pathPattern, "pathPattern"));
        Objects.requireNonNull(base, "base");
    }
}
