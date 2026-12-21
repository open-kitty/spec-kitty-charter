package ai.speckitty.charter.packs.infra.storage;

import static ai.speckitty.charter.packs.infra.storage.YamlFields.mappings;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.optional;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.required;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.strings;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.packs.domain.PackContents.SchemaViolation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The YAML form of the mission type, in the sanitized shape only (ADR-0044). The schema has already refused unknown and
 * retired keys before {@link #read(Map)} runs, so this format reads no retired spelling and has no fallback for one.
 * It writes keys in schema order: {@code schema_version, id, title, description, content, requires_substantive_spec,
 * requirement_kinds, path_conventions, expected_output_artifacts, steps, on_demand_steps}, each requirement kind as
 * {@code prefix, term, coverage}; it leaves out every empty optional list (S16), so an absent {@code requirement_kinds}
 * stays absent. The rule the schema cannot state, a requirement-kind prefix repeated within the type (ADR-0092), is
 * reported as a {@code uniqueItems} violation at the repeat's prefix, so validate mode and the load refuse the same file
 * with a pointer.
 */
enum MissionTypeYaml implements YamlFormat<MissionTypeDso> {
    /** The format. */
    INSTANCE;

    /** The keys of {@code path_conventions}, in schema order. */
    private static final List<String> CONVENTIONS =
            List.of("workspace", "tests", "deliverables", "documentation", "data");

    private static final String REQUIREMENT_KINDS = "requirement_kinds";

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.MISSION_TYPE;
    }

    @Override
    public Class<MissionTypeDso> dsoType() {
        return MissionTypeDso.class;
    }

    @Override
    public MissionTypeDso read(Map<?, ?> root) {
        Map<String, String> conventions = new LinkedHashMap<>();
        if (root.get("path_conventions") instanceof Map<?, ?> written) {
            for (String key : CONVENTIONS) {
                optional(written, key).ifPresent(value -> conventions.put(key, value));
            }
        }
        return new MissionTypeDso(
                required(root, "id"),
                required(root, "schema_version"),
                required(root, "title"),
                required(root, "description"),
                optional(root, "content"),
                Boolean.TRUE.equals(root.get("requires_substantive_spec")),
                kinds(root),
                conventions,
                artifacts(root, "expected_output_artifacts"),
                steps(root, "steps"),
                steps(root, "on_demand_steps"));
    }

    private static List<MissionTypeDso.Kind> kinds(Map<?, ?> root) {
        List<MissionTypeDso.Kind> kinds = new ArrayList<>();
        for (Map<?, ?> k : mappings(root, REQUIREMENT_KINDS)) {
            kinds.add(new MissionTypeDso.Kind(required(k, "prefix"), required(k, "term"), required(k, "coverage")));
        }
        return kinds;
    }

    /** Each requirement-kind prefix that stands again, reported once, at its first repeat (ADR-0092). */
    @Override
    public List<SchemaViolation> rules(Map<?, ?> root, String file) {
        List<Map<?, ?>> kinds = mappings(root, REQUIREMENT_KINDS);
        Set<String> seen = new HashSet<>();
        Set<String> reported = new HashSet<>();
        List<SchemaViolation> violations = new ArrayList<>();
        for (int i = 0; i < kinds.size(); i++) {
            String prefix = required(kinds.get(i), "prefix");
            if (!seen.add(prefix) && reported.add(prefix)) {
                violations.add(new SchemaViolation(
                        file,
                        List.of(REQUIREMENT_KINDS, String.valueOf(i), "prefix"),
                        "uniqueItems",
                        Optional.empty(),
                        Optional.of(prefix),
                        Map.of()));
            }
        }
        return violations;
    }

    private static List<MissionTypeDso.Step> steps(Map<?, ?> root, String key) {
        List<MissionTypeDso.Step> steps = new ArrayList<>();
        for (Map<?, ?> s : mappings(root, key)) {
            steps.add(new MissionTypeDso.Step(
                    required(s, "id"),
                    required(s, "title"),
                    optional(s, "description"),
                    optional(s, "role"),
                    optional(s, "model_tier"),
                    optional(s, "prompt_path"),
                    optional(s, "guidelines_path"),
                    artifacts(s, "expected_input_artifacts"),
                    artifacts(s, "expected_output_artifacts"),
                    substeps(s),
                    Optional.empty(),
                    Optional.empty()));
        }
        return steps;
    }

    private static List<MissionTypeDso.Substep> substeps(Map<?, ?> step) {
        List<MissionTypeDso.Substep> substeps = new ArrayList<>();
        for (Map<?, ?> s : mappings(step, "substeps")) {
            List<MissionTypeDso.Input> inputs = new ArrayList<>();
            for (Map<?, ?> i : mappings(s, "inputs")) {
                inputs.add(new MissionTypeDso.Input(
                        required(i, "flag"), required(i, "source"), Boolean.TRUE.equals(i.get("optional"))));
            }
            Optional<MissionTypeDso.Delegation> delegation = s.get("delegates_to") instanceof Map<?, ?> d
                    ? Optional.of(new MissionTypeDso.Delegation(required(d, "kind"), strings(d, "candidates")))
                    : Optional.empty();
            substeps.add(new MissionTypeDso.Substep(
                    required(s, "id"),
                    required(s, "description"),
                    optional(s, "command"),
                    inputs,
                    delegation,
                    optional(s, "guidance")));
        }
        return substeps;
    }

    private static List<MissionTypeDso.Artifact> artifacts(Map<?, ?> owner, String key) {
        List<MissionTypeDso.Artifact> artifacts = new ArrayList<>();
        for (Map<?, ?> a : mappings(owner, key)) {
            artifacts.add(new MissionTypeDso.Artifact(
                    required(a, "artifact_key"),
                    optional(a, "artifact_class"),
                    required(a, "path_pattern"),
                    Boolean.TRUE.equals(a.get("blocking")),
                    optional(a, "template_path")));
        }
        return artifacts;
    }

    @Override
    public String write(MissionTypeDso type) {
        YamlDumpEmitter out = new YamlDumpEmitter()
                .scalar("schema_version", type.schemaVersion())
                .scalar("id", type.id())
                .scalar("title", type.title())
                .scalar("description", type.description())
                .scalar("content", type.content());
        if (type.requiresSubstantiveSpec()) {
            out.present("requires_substantive_spec", true);
        }
        out.mappings(REQUIREMENT_KINDS, writeKinds(type.requirementKinds()));
        if (!type.pathConventions().isEmpty()) {
            out.present("path_conventions", new LinkedHashMap<String, Object>(type.pathConventions()));
        }
        return out.mappings("expected_output_artifacts", writeArtifacts(type.expectedOutputArtifacts()))
                .mappings("steps", writeSteps(type.steps()))
                .mappings("on_demand_steps", writeSteps(type.onDemandSteps()))
                .dump();
    }

    private static List<Map<String, Object>> writeKinds(List<MissionTypeDso.Kind> kinds) {
        List<Map<String, Object>> written = new ArrayList<>();
        for (MissionTypeDso.Kind kind : kinds) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("prefix", kind.prefix());
            out.put("term", kind.term());
            out.put("coverage", kind.coverage());
            written.add(out);
        }
        return written;
    }

    private static List<Map<String, Object>> writeSteps(List<MissionTypeDso.Step> steps) {
        List<Map<String, Object>> written = new ArrayList<>();
        for (MissionTypeDso.Step step : steps) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("id", step.id());
            out.put("title", step.title());
            YamlDumpEmitter.scalarInto(out, "description", step.description());
            YamlDumpEmitter.scalarInto(out, "role", step.role());
            YamlDumpEmitter.scalarInto(out, "model_tier", step.modelTier());
            YamlDumpEmitter.scalarInto(out, "prompt_path", step.promptPath());
            YamlDumpEmitter.scalarInto(out, "guidelines_path", step.guidelinesPath());
            YamlDumpEmitter.mappingsInto(
                    out, "expected_input_artifacts", writeArtifacts(step.expectedInputArtifacts()));
            YamlDumpEmitter.mappingsInto(
                    out, "expected_output_artifacts", writeArtifacts(step.expectedOutputArtifacts()));
            YamlDumpEmitter.mappingsInto(out, "substeps", writeSubsteps(step.substeps()));
            written.add(out);
        }
        return written;
    }

    private static List<Map<String, Object>> writeSubsteps(List<MissionTypeDso.Substep> substeps) {
        List<Map<String, Object>> written = new ArrayList<>();
        for (MissionTypeDso.Substep substep : substeps) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("id", substep.id());
            out.put("description", substep.description());
            YamlDumpEmitter.scalarInto(out, "command", substep.command());
            List<Map<String, Object>> inputs = new ArrayList<>();
            for (MissionTypeDso.Input input : substep.inputs()) {
                Map<String, Object> entry = YamlDumpEmitter.mapping();
                entry.put("flag", input.flag());
                entry.put("source", input.source());
                if (input.optional()) {
                    entry.put("optional", true);
                }
                inputs.add(entry);
            }
            YamlDumpEmitter.mappingsInto(out, "inputs", inputs);
            substep.delegatesTo().ifPresent(delegation -> {
                Map<String, Object> delegatesTo = YamlDumpEmitter.mapping();
                delegatesTo.put("kind", delegation.kind());
                YamlDumpEmitter.stringsInto(delegatesTo, "candidates", delegation.candidates());
                out.put("delegates_to", delegatesTo);
            });
            YamlDumpEmitter.scalarInto(out, "guidance", substep.guidance());
            written.add(out);
        }
        return written;
    }

    private static List<Map<String, Object>> writeArtifacts(List<MissionTypeDso.Artifact> artifacts) {
        List<Map<String, Object>> written = new ArrayList<>();
        for (MissionTypeDso.Artifact artifact : artifacts) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("artifact_key", artifact.artifactKey());
            YamlDumpEmitter.scalarInto(out, "artifact_class", artifact.artifactClass());
            out.put("path_pattern", artifact.pathPattern());
            if (artifact.blocking()) {
                out.put("blocking", true);
            }
            YamlDumpEmitter.scalarInto(out, "template_path", artifact.templatePath());
            written.add(out);
        }
        return written;
    }
}
