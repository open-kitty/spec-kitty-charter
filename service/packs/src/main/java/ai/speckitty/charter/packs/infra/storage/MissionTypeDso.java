package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.packs.domain.markdown.MarkdownDocument;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The persistence shape of a mission type: the {@code mission-type} schema's fields (ADR-0044), each step with its
 * prompt and guidelines held as Markdown documents once the store has read the companions.
 *
 * @param id the {@code id}, the file stem
 * @param schemaVersion the {@code schema_version}
 * @param title the {@code title}
 * @param description the {@code description}
 * @param content the {@code content}, when present
 * @param requiresSubstantiveSpec whether {@code requires_substantive_spec: true} is written
 * @param requirementKinds the {@code requirement_kinds}, in written order; empty when absent (ADR-0092)
 * @param pathConventions the {@code path_conventions} in written order, empty when absent
 * @param expectedOutputArtifacts the type's {@code expected_output_artifacts}
 * @param steps the {@code steps}, in order
 * @param onDemandSteps the {@code on_demand_steps}, in written order
 * @param workPackageLifecycle the {@code work_package_lifecycle}, when present (ADR-0089 decision 1)
 */
record MissionTypeDso(
        String id,
        String schemaVersion,
        String title,
        String description,
        Optional<String> content,
        boolean requiresSubstantiveSpec,
        List<Kind> requirementKinds,
        Map<String, String> pathConventions,
        List<Artifact> expectedOutputArtifacts,
        List<Step> steps,
        List<Step> onDemandSteps,
        Optional<WorkPackageLifecycle> workPackageLifecycle) {

    /**
     * Checks that every component is present and copies the collections.
     *
     * @param id the id
     * @param schemaVersion the schema version
     * @param title the title
     * @param description the description
     * @param content the content, possibly empty
     * @param requiresSubstantiveSpec the flag
     * @param requirementKinds the requirement kinds, possibly empty
     * @param pathConventions the conventions, possibly empty
     * @param expectedOutputArtifacts the type's outputs
     * @param steps the steps
     * @param onDemandSteps the on-demand steps
     * @param workPackageLifecycle the work-package lifecycle, possibly empty
     */
    MissionTypeDso {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(schemaVersion, "schemaVersion");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(content, "content");
        requirementKinds = List.copyOf(requirementKinds);
        pathConventions = Collections.unmodifiableMap(new LinkedHashMap<>(pathConventions));
        expectedOutputArtifacts = List.copyOf(expectedOutputArtifacts);
        steps = List.copyOf(steps);
        onDemandSteps = List.copyOf(onDemandSteps);
        Objects.requireNonNull(workPackageLifecycle, "workPackageLifecycle");
    }

    /**
     * The shape with its steps replaced, as the store fills in their companions.
     *
     * @param newSteps the steps
     * @param newOnDemandSteps the on-demand steps
     * @return the shape
     */
    MissionTypeDso withSteps(List<Step> newSteps, List<Step> newOnDemandSteps) {
        return new MissionTypeDso(
                id,
                schemaVersion,
                title,
                description,
                content,
                requiresSubstantiveSpec,
                requirementKinds,
                pathConventions,
                expectedOutputArtifacts,
                newSteps,
                newOnDemandSteps,
                workPackageLifecycle);
    }

    /**
     * The {@code work_package_lifecycle}, its members as written (ADR-0089 decisions 1 and 6).
     *
     * @param lifecycle the {@code lifecycle} reference as written, qualifier included
     * @param addGuards the {@code add_guards}, in written order; empty when absent
     */
    record WorkPackageLifecycle(String lifecycle, List<AddedGuards> addGuards) {
        /**
         * Checks the parts and copies the list.
         *
         * @param lifecycle the reference
         * @param addGuards the added guards
         */
        WorkPackageLifecycle {
            Objects.requireNonNull(lifecycle, "lifecycle");
            addGuards = List.copyOf(addGuards);
        }
    }

    /**
     * An {@code add_guards} or {@code add_lifecycle_guards} entry, as written.
     *
     * @param from the {@code transition.from}
     * @param to the {@code transition.to}
     * @param guard the {@code guard} entries, in written order
     */
    record AddedGuards(String from, String to, List<LifecycleDso.GuardEntry> guard) {
        /**
         * Checks the parts and copies the list.
         *
         * @param from the source state
         * @param to the target state
         * @param guard the guard entries
         */
        AddedGuards {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            guard = List.copyOf(guard);
        }
    }

    /**
     * A step's {@code transitions} entry, as written (ADR-0050 decision 8).
     *
     * @param to the {@code to}
     * @param event the {@code event}, when stated
     * @param guard the {@code guard} entries, in written order
     */
    record Transition(String to, Optional<String> event, List<LifecycleDso.GuardEntry> guard) {
        /**
         * Checks the parts and copies the list.
         *
         * @param to the target
         * @param event the event
         * @param guard the guard entries
         */
        Transition {
            Objects.requireNonNull(to, "to");
            Objects.requireNonNull(event, "event");
            guard = List.copyOf(guard);
        }
    }

    /**
     * What a step writes about progression: {@code transitions}, {@code work_package_moves} (each move's {@code
     * transition} as a {@code from}, {@code to} pair) and {@code completes_when.work_packages_in}; each empty when
     * absent.
     *
     * @param transitions the transitions
     * @param moves the moves, each as {@code [from, to]}
     * @param completesWhen the completion states
     */
    record Progression(List<Transition> transitions, List<List<String>> moves, List<String> completesWhen) {
        /** Nothing written. */
        static final Progression NONE = new Progression(List.of(), List.of(), List.of());

        /**
         * Copies the lists.
         *
         * @param transitions the transitions
         * @param moves the moves
         * @param completesWhen the completion states
         */
        Progression {
            transitions = List.copyOf(transitions);
            moves = moves.stream().map(List::copyOf).toList();
            completesWhen = List.copyOf(completesWhen);
        }
    }

    /**
     * A {@code requirement_kinds} entry, its members as written.
     *
     * @param prefix the {@code prefix}
     * @param term the {@code term}, a term reference as written, qualifier included
     * @param coverage the {@code coverage} token
     */
    record Kind(String prefix, String term, String coverage) {

        /**
         * Checks that every component is present.
         *
         * @param prefix the prefix
         * @param term the term
         * @param coverage the coverage
         */
        Kind {
            Objects.requireNonNull(prefix, "prefix");
            Objects.requireNonNull(term, "term");
            Objects.requireNonNull(coverage, "coverage");
        }
    }

    /**
     * A step sub-item.
     *
     * @param id the step's {@code id}
     * @param title the {@code title}
     * @param description the {@code description}, when present
     * @param role the {@code role}, when present
     * @param modelTier the {@code model_tier}, when present (ADR-0080 decision 12)
     * @param promptPath the {@code prompt_path}, when present
     * @param guidelinesPath the {@code guidelines_path}, when present
     * @param expectedInputArtifacts the {@code expected_input_artifacts}
     * @param expectedOutputArtifacts the {@code expected_output_artifacts}
     * @param substeps the {@code substeps}, in written order
     * @param prompt the prompt document, once read
     * @param guidelines the guidelines document, once read
     * @param progression the {@code transitions}, {@code work_package_moves} and {@code completes_when} it writes
     */
    record Step(
            String id,
            String title,
            Optional<String> description,
            Optional<String> role,
            Optional<String> modelTier,
            Optional<String> promptPath,
            Optional<String> guidelinesPath,
            List<Artifact> expectedInputArtifacts,
            List<Artifact> expectedOutputArtifacts,
            List<Substep> substeps,
            Optional<MarkdownDocument> prompt,
            Optional<MarkdownDocument> guidelines,
            Progression progression) {

        /**
         * Checks that every component is present and copies the lists.
         *
         * @param id the id
         * @param title the title
         * @param description the description, possibly empty
         * @param role the role, possibly empty
         * @param modelTier the model tier, possibly empty
         * @param promptPath the prompt path, possibly empty
         * @param guidelinesPath the guidelines path, possibly empty
         * @param expectedInputArtifacts the inputs
         * @param expectedOutputArtifacts the outputs
         * @param substeps the substeps
         * @param prompt the prompt document, possibly empty
         * @param guidelines the guidelines document, possibly empty
         * @param progression the progression the step writes
         */
        Step {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(description, "description");
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(modelTier, "modelTier");
            Objects.requireNonNull(promptPath, "promptPath");
            Objects.requireNonNull(guidelinesPath, "guidelinesPath");
            expectedInputArtifacts = List.copyOf(expectedInputArtifacts);
            expectedOutputArtifacts = List.copyOf(expectedOutputArtifacts);
            substeps = List.copyOf(substeps);
            Objects.requireNonNull(prompt, "prompt");
            Objects.requireNonNull(guidelines, "guidelines");
            Objects.requireNonNull(progression, "progression");
        }

        /**
         * The step with its companion documents.
         *
         * @param newPrompt the prompt document, possibly empty
         * @param newGuidelines the guidelines document, possibly empty
         * @return the step
         */
        Step withDocuments(Optional<MarkdownDocument> newPrompt, Optional<MarkdownDocument> newGuidelines) {
            return new Step(
                    id,
                    title,
                    description,
                    role,
                    modelTier,
                    promptPath,
                    guidelinesPath,
                    expectedInputArtifacts,
                    expectedOutputArtifacts,
                    substeps,
                    newPrompt,
                    newGuidelines,
                    progression);
        }
    }

    /**
     * A substep sub-item of a step.
     *
     * @param id the {@code id}
     * @param description the {@code description}
     * @param command the {@code command}, when present
     * @param inputs the {@code inputs}, in written order
     * @param delegatesTo the {@code delegates_to}, when present
     * @param guidance the {@code guidance}, when present
     */
    record Substep(
            String id,
            String description,
            Optional<String> command,
            List<Input> inputs,
            Optional<Delegation> delegatesTo,
            Optional<String> guidance) {

        /**
         * Checks that every component is present and copies the inputs.
         *
         * @param id the id
         * @param description the description
         * @param command the command, possibly empty
         * @param inputs the inputs
         * @param delegatesTo the delegation, possibly empty
         * @param guidance the guidance, possibly empty
         */
        Substep {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(description, "description");
            Objects.requireNonNull(command, "command");
            inputs = List.copyOf(inputs);
            Objects.requireNonNull(delegatesTo, "delegatesTo");
            Objects.requireNonNull(guidance, "guidance");
        }
    }

    /**
     * An input of a substep's command.
     *
     * @param flag the {@code flag}
     * @param source the {@code source}
     * @param optional whether {@code optional: true} is written
     */
    record Input(String flag, String source, boolean optional) {

        /**
         * Checks that every component is present.
         *
         * @param flag the flag
         * @param source the source
         * @param optional the flag
         */
        Input {
            Objects.requireNonNull(flag, "flag");
            Objects.requireNonNull(source, "source");
        }
    }

    /**
     * The {@code delegates_to} of a substep.
     *
     * @param kind the {@code kind} token
     * @param candidates the {@code candidates}, as written, in written order
     */
    record Delegation(String kind, List<String> candidates) {

        /**
         * Checks the kind and copies the candidates.
         *
         * @param kind the kind
         * @param candidates the candidates
         */
        Delegation {
            Objects.requireNonNull(kind, "kind");
            candidates = List.copyOf(candidates);
        }
    }

    /**
     * An expected artifact entry: an input has no class and no template.
     *
     * @param artifactKey the {@code artifact_key}
     * @param artifactClass the {@code artifact_class} of an output; empty for an input
     * @param pathPattern the {@code path_pattern}
     * @param base the {@code base}, when present
     * @param blocking whether {@code blocking: true} is written
     * @param templatePath the {@code template_path} of an output, when present
     */
    record Artifact(
            String artifactKey,
            Optional<String> artifactClass,
            String pathPattern,
            Optional<String> base,
            boolean blocking,
            Optional<String> templatePath) {

        /**
         * Checks that every component is present.
         *
         * @param artifactKey the key
         * @param artifactClass the class, possibly empty
         * @param pathPattern the glob
         * @param base the base, possibly empty
         * @param blocking the flag
         * @param templatePath the template path, possibly empty
         */
        Artifact {
            Objects.requireNonNull(artifactKey, "artifactKey");
            Objects.requireNonNull(artifactClass, "artifactClass");
            Objects.requireNonNull(pathPattern, "pathPattern");
            Objects.requireNonNull(base, "base");
            Objects.requireNonNull(templatePath, "templatePath");
        }
    }
}
