package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.missions.domain.GuardEntry;
import ai.speckitty.charter.missions.domain.Lifecycle;
import ai.speckitty.charter.missions.domain.LifecycleAction;
import ai.speckitty.charter.missions.domain.LifecycleState;
import ai.speckitty.charter.missions.domain.LifecycleTransition;
import ai.speckitty.charter.missions.domain.MissionStep;
import ai.speckitty.charter.missions.domain.MissionType;
import ai.speckitty.charter.missions.domain.StateEdge;
import ai.speckitty.charter.missions.domain.StepTransition;
import ai.speckitty.charter.missions.domain.WorkPackageLifecycle;
import ai.speckitty.charter.packs.domain.Asset;
import ai.speckitty.charter.packs.domain.AssetFile;
import ai.speckitty.charter.packs.domain.Guard;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.domain.ReferenceFacts;
import ai.speckitty.charter.packs.domain.rules.ReferenceClosure;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the reference closure ({@link ReferenceClosure}) judges of an artifact, as the packs domain can name it (#355): a
 * lifecycle and a mission type are the missions slice's values, which the packs domain does not name
 * ({@code SLICES_DO_NOT_CROSS}), so the storage edge gives the rule their guard entries and output templates. It decides
 * nothing; the rule does.
 */
final class ReferenceSubjects {

    private ReferenceSubjects() {}

    /**
     * The subject of an artifact the closure judges.
     *
     * @param artifact any artifact
     * @return its subject; empty for a kind the closure does not judge
     */
    static Optional<ReferenceFacts.Subject> of(CharterArtifact artifact) {
        return switch (artifact) {
            case Asset asset -> Optional.of(new ReferenceFacts.AssetSubject(asset));
            case Guard guard -> Optional.of(new ReferenceFacts.GuardSubject(guard));
            case Lifecycle lifecycle -> Optional.of(lifecycle(lifecycle));
            case MissionType type -> Optional.of(missionType(type));
            default -> Optional.empty();
        };
    }

    /**
     * The subjects of an aggregate's artifacts, in its order.
     *
     * @param pack the aggregate
     * @return the subjects
     */
    static List<ReferenceFacts.Subject> of(Pack pack) {
        return pack.artifacts().stream()
                .flatMap(artifact -> of(artifact).stream())
                .toList();
    }

    /**
     * The closure over an aggregate: its artifacts, its asset payloads and its mission types' own templates.
     *
     * @param pack the aggregate
     * @return the closure
     */
    static ReferenceClosure closure(Pack pack) {
        return ReferenceClosure.of(
                of(pack),
                pack.assetFiles().stream().map(AssetFile::path).collect(Collectors.toSet()),
                ReferenceClosure.namable(pack.templates()),
                EmbeddedSchemas.PORT);
    }

    /**
     * The finding a write refuses an aggregate with, when one of its artifacts does not close: the first mission type's,
     * then the first other artifact's, in the aggregate's order. A mission type that does not close only because its
     * lifecycle does not is a cascade, and the cause is named first.
     *
     * @param pack the aggregate as it will be written
     * @return the finding; empty when every artifact closes
     */
    static Optional<ReferenceClosure.Finding> firstRefusal(Pack pack) {
        List<ReferenceClosure.Finding> findings = closure(pack).findings(of(pack));
        return findings.stream()
                .filter(finding -> finding.subject() instanceof ReferenceFacts.MissionTypeView && !finding.cascades())
                .findFirst()
                .or(() ->
                        findings.stream().filter(finding -> !finding.cascades()).findFirst())
                .or(() -> findings.stream().findFirst());
    }

    private static ReferenceFacts.LifecycleView lifecycle(Lifecycle lifecycle) {
        Set<ReferenceFacts.Edge> edges = new LinkedHashSet<>();
        for (LifecycleTransition transition : lifecycle.transitions()) {
            lifecycle
                    .sources(transition)
                    .forEach(source -> edges.add(new ReferenceFacts.Edge(source, transition.to())));
        }
        return new ReferenceFacts.LifecycleView(
                lifecycle.urn(),
                lifecycle.localId(),
                lifecycle.transitions().stream()
                        .map(ReferenceSubjects::transition)
                        .toList(),
                lifecycle.states().stream().map(LifecycleState::id).toList(),
                edges,
                lifecycle.transitions().stream()
                        .map(transition -> transition.event().orElse(StepTransition.NEXT))
                        .collect(Collectors.toSet()));
    }

    private static ReferenceFacts.TransitionView transition(LifecycleTransition transition) {
        return new ReferenceFacts.TransitionView(
                transition.describe(),
                transition.guards().stream().map(ReferenceSubjects::entry).toList(),
                transition.actions().stream()
                        .filter(LifecycleAction.Run.class::isInstance)
                        .map(LifecycleAction.Run.class::cast)
                        .map(run -> new ReferenceFacts.RunView(
                                run.asset().crossPack(),
                                run.asset().id(),
                                run.asset().spelling()))
                        .toList());
    }

    private static ReferenceFacts.GuardEntryView entry(GuardEntry entry) {
        return new ReferenceFacts.GuardEntryView(
                entry.ref().crossPack(), entry.ref().id(), entry.ref().spelling(), entry.config());
    }

    private static ReferenceFacts.MissionTypeView missionType(MissionType type) {
        return new ReferenceFacts.MissionTypeView(
                type.urn(),
                type.localId(),
                type.templateReferences().stream()
                        .map(reference -> new ReferenceFacts.OutputTemplate(
                                reference.step(), reference.templatePath(), reference.templateId(type.id())))
                        .toList(),
                type.workPackageLifecycle().map(lifecycle -> binding(type, lifecycle)),
                stepGuards(type));
    }

    /**
     * A mission type's work-package lifecycle binding, as the closure and the compose judge it (ADR-0089 decision 7).
     *
     * @param type the mission type
     * @param lifecycle its {@code work_package_lifecycle}
     * @return the view
     */
    static ReferenceFacts.BindingView binding(MissionType type, WorkPackageLifecycle lifecycle) {
        List<ReferenceFacts.StepEdge> moves = new ArrayList<>();
        List<ReferenceFacts.StepState> completion = new ArrayList<>();
        Stream.concat(type.steps().stream(), type.onDemandSteps().stream()).forEach(step -> {
            step.progression()
                    .workPackageMoves()
                    .forEach(move -> moves.add(new ReferenceFacts.StepEdge(step.id(), edge(move))));
            step.progression()
                    .completesWhen()
                    .forEach(state -> completion.add(new ReferenceFacts.StepState(step.id(), state)));
        });
        return new ReferenceFacts.BindingView(
                lifecycle.lifecycle().crossPack(),
                lifecycle.lifecycle().id(),
                lifecycle.lifecycle().spelling(),
                moves,
                completion,
                lifecycle.addGuards().stream()
                        .map(added -> new ReferenceFacts.AddedGuardsView(
                                edge(added.transition()),
                                added.guards().stream()
                                        .map(ReferenceSubjects::entry)
                                        .toList()))
                        .toList());
    }

    /**
     * The guard entries of a mission type's steps' Mission-level transitions, each with the transition it guards.
     *
     * @param type the mission type
     * @return the entries, in authored order
     */
    static List<ReferenceFacts.StepGuard> stepGuards(MissionType type) {
        // A step transition's guard guards the Mission, whose history is every step transition of the type.
        Optional<ReferenceFacts.SubjectEvents> mission = Optional.of(new ReferenceFacts.SubjectEvents(
                "mission type '" + type.localId() + "'",
                type.steps().stream()
                        .flatMap(step -> step.progression().transitions().stream())
                        .map(StepTransition::effectiveEvent)
                        .collect(Collectors.toSet())));
        List<ReferenceFacts.StepGuard> guards = new ArrayList<>();
        for (MissionStep step : type.steps()) {
            for (StepTransition transition : step.progression().transitions()) {
                String where = "step '" + step.id() + "' transition to '" + transition.to() + "'"
                        + transition.event().map(event -> " on '" + event + "'").orElse("");
                transition.guards().forEach(g -> guards.add(new ReferenceFacts.StepGuard(where, entry(g), mission)));
            }
        }
        return guards;
    }

    private static ReferenceFacts.Edge edge(StateEdge edge) {
        return new ReferenceFacts.Edge(edge.from(), edge.to());
    }
}
