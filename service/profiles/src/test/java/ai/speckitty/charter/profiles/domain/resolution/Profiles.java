package ai.speckitty.charter.profiles.domain.resolution;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.AgentProfileIdentifier;
import ai.speckitty.charter.profiles.domain.ArtifactReference;
import ai.speckitty.charter.profiles.domain.Collaboration;
import ai.speckitty.charter.profiles.domain.DirectiveReference;
import ai.speckitty.charter.profiles.domain.Exclusion;
import ai.speckitty.charter.profiles.domain.ModeDefault;
import ai.speckitty.charter.profiles.domain.Performer;
import ai.speckitty.charter.profiles.domain.SelfReviewStep;
import ai.speckitty.charter.profiles.domain.Specialization;
import ai.speckitty.charter.profiles.domain.SpecializationContext;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Fixtures of the folds' tests: abridged profiles, and a profile's content as the field table reads it. */
final class Profiles {

    static final Specialization REVIEW = new Specialization(
            "Code quality",
            Optional.of("Architectural constraints"),
            Optional.of("Implementing changes"),
            Optional.empty());

    static final Collaboration REVIEW_COLLABORATION = new Collaboration(
            List.of("implementer", "planner"),
            List.of("implementer"),
            List.of(),
            List.of("review-report"),
            List.of(),
            List.of("review", "approve"));

    /** The directives a built-in profile writes, bare, since built-in holds them. */
    static final DirectiveReference D001 =
            new DirectiveReference("DIRECTIVE_001", "Architectural Integrity Standard", "Enforce boundaries");

    static final DirectiveReference D030 =
            new DirectiveReference("DIRECTIVE_030", "Test and Typecheck Quality Gate", "Gates are green");

    /** The same directives as an enhancer of another pack writes them: qualified with built-in (#673). */
    static final DirectiveReference BUILT_IN_D001 = qualified("built-in", D001);

    static final DirectiveReference BUILT_IN_D030 = qualified("built-in", D030);

    /** The directive org-base holds, as org-base writes it, bare. */
    static final DirectiveReference D038 =
            new DirectiveReference("DIRECTIVE_038", "Structured Prompt Change-Boundary", "Stay inside the canvas");

    /** A directive reference as a profile of another pack writes it: {@code <pack>::<code>}. */
    static DirectiveReference qualified(String pack, DirectiveReference reference) {
        return new DirectiveReference(pack + "::" + reference.code(), reference.name(), reference.rationale());
    }

    private Profiles() {}

    /** A profile with only the required fields. */
    static AgentProfile.Builder minimal(String id, String pack, Specialization specialization) {
        return AgentProfile.builder()
                .id(new AgentProfileIdentifier(id))
                .packId(new PackIdentifier(pack))
                .name("Name of " + id)
                .role("reviewer")
                .purpose("Purpose of " + id)
                .specialization(specialization);
    }

    /** An abridged reviewer: a field of each kind, scalar, list, object and list of objects. */
    static AgentProfile.Builder reviewer(String id, String pack) {
        return minimal(id, pack, REVIEW)
                .description(Optional.of("Quality assurance"))
                .capability("code-review")
                .capability("security-audit")
                .routingPriority(Optional.of(50))
                .maxConcurrentTasks(Optional.of(8))
                .collaboration(REVIEW_COLLABORATION)
                .modeDefault(new ModeDefault("code-review", "Line-by-line review", "Pull requests"))
                .specializationContext(
                        new SpecializationContext(List.of("src/**/*.java"), List.of("review"), List.of(), List.of()))
                .directiveReference(D001)
                .directiveReference(D030)
                .tacticReference(new ArtifactReference("code-review-incremental", "Read intent first"));
    }

    /**
     * A profile that declares every field of the table, each with a value built from {@code tag}, so two tags give two
     * profiles whose every field differs: each a losing replacement of the other's. The schema version is one of the two
     * the schema allows, so two profiles take the two.
     */
    static AgentProfile everyField(String id, String pack, String tag, String schemaVersion) {
        return minimal(
                        id,
                        pack,
                        new Specialization(
                                "Focus " + tag,
                                Optional.of("Awareness " + tag),
                                Optional.of("Avoid " + tag),
                                Optional.of("Priority " + tag)))
                .schemaVersion(Optional.of(schemaVersion))
                .description(Optional.of("Description " + tag))
                .altRole("alt-" + tag)
                .avatarImage(Optional.of("avatars/" + tag + ".png"))
                .capability("capability-" + tag)
                .routingPriority(Optional.of(10 + tag.length()))
                .maxConcurrentTasks(Optional.of(2 + tag.length()))
                .model(Optional.of("model-" + tag))
                .effort(Optional.of("effort-" + tag))
                .collaboration(new Collaboration(
                        List.of("hands-off-" + tag),
                        List.of("works-with-" + tag),
                        List.of("escalates-" + tag),
                        List.of("output-" + tag),
                        List.of("input-" + tag),
                        List.of("canonical-verb-" + tag)))
                .modeDefault(new ModeDefault("mode-" + tag, "Mode " + tag, "Use " + tag))
                .initializationDeclaration(Optional.of("I am " + tag + "."))
                .performer(Optional.of(Performer.AGENT))
                .specializationContext(new SpecializationContext(
                        List.of("src/" + tag + "/**"),
                        List.of("keyword-" + tag),
                        List.of("style-" + tag),
                        List.of("complexity-" + tag)))
                .applicability(new ApplicabilityCondition(
                        FacetReference.parse("language"), ApplicabilityCondition.Mode.ANY_OF, List.of(tag)))
                .directiveReference(new DirectiveReference("DIRECTIVE_9" + tag.length(), "Directive " + tag, "Why"))
                .tacticReference(new ArtifactReference("tactic-" + tag, "Tactic " + tag))
                .toolguideReference(new ArtifactReference("toolguide-" + tag, "Toolguide " + tag))
                .styleguideReference(new ArtifactReference("styleguide-" + tag, "Styleguide " + tag))
                .selfReviewStep(new SelfReviewStep("Step " + tag, Optional.of("check-" + tag), "Gate " + tag))
                .excluding(
                        Optional.of(new Exclusion.FieldValues(Map.of("tactic-references", List.of("excluded-" + tag)))))
                .build();
    }

    /** The profile's content: every field the table lists, by schema name, as its shape; absent fields are left out. */
    static Map<String, Object> content(AgentProfile profile) {
        Map<String, Object> content = new LinkedHashMap<>();
        for (ProfileField field : ProfileField.values()) {
            Object shape = field.shapeOf(profile);
            if (shape != null) {
                content.put(field.yamlName(), shape);
            }
        }
        return content;
    }

    /** The content without the identity fields. */
    static Map<String, Object> nonIdentity(AgentProfile profile) {
        Map<String, Object> content = content(profile);
        for (ProfileField field : ProfileField.values()) {
            if (field.identity()) {
                content.remove(field.yamlName());
            }
        }
        return content;
    }
}
