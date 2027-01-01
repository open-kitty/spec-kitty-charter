package ai.speckitty.charter.missions.infra.api;

import ai.speckitty.charter.api.model.Artifact;
import ai.speckitty.charter.api.model.Link;
import ai.speckitty.charter.api.model.MissionActionAsset;
import ai.speckitty.charter.api.model.MissionActionEvent;
import ai.speckitty.charter.api.model.MissionCompletesWhen;
import ai.speckitty.charter.api.model.MissionExpectedArtifact;
import ai.speckitty.charter.api.model.MissionExpectedInput;
import ai.speckitty.charter.api.model.MissionGuard;
import ai.speckitty.charter.api.model.MissionGuardEntry;
import ai.speckitty.charter.api.model.MissionGuardLimits;
import ai.speckitty.charter.api.model.MissionGuardSource;
import ai.speckitty.charter.api.model.MissionLifecycleAction;
import ai.speckitty.charter.api.model.MissionLifecycleState;
import ai.speckitty.charter.api.model.MissionLifecycleTransition;
import ai.speckitty.charter.api.model.MissionPathConventions;
import ai.speckitty.charter.api.model.MissionSkeleton;
import ai.speckitty.charter.api.model.MissionSkeletonSummary;
import ai.speckitty.charter.api.model.MissionStep;
import ai.speckitty.charter.api.model.MissionStepSummary;
import ai.speckitty.charter.api.model.MissionStepTransition;
import ai.speckitty.charter.api.model.MissionSubstep;
import ai.speckitty.charter.api.model.MissionSubstepDelegation;
import ai.speckitty.charter.api.model.MissionSubstepDelegationCandidate;
import ai.speckitty.charter.api.model.MissionSubstepInput;
import ai.speckitty.charter.api.model.MissionType;
import ai.speckitty.charter.api.model.MissionWorkPackageLifecycle;
import ai.speckitty.charter.api.model.MissionWorkPackageMove;
import ai.speckitty.charter.api.model.RequirementKind;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.kernel.transport.EntityTags;
import ai.speckitty.charter.kernel.transport.HeaderNames;
import ai.speckitty.charter.missions.application.Fingerprinted;
import ai.speckitty.charter.missions.application.GuardDefinition;
import ai.speckitty.charter.missions.application.HeldArtifact;
import ai.speckitty.charter.missions.application.MissionTypeView;
import ai.speckitty.charter.missions.application.PackRead;
import ai.speckitty.charter.missions.application.ResolvedDefinition;
import ai.speckitty.charter.missions.application.SkeletonView;
import ai.speckitty.charter.missions.application.StepView;
import ai.speckitty.charter.missions.domain.ExpectedArtifact;
import ai.speckitty.charter.missions.domain.ExpectedInput;
import ai.speckitty.charter.missions.domain.PathConventions;
import ai.speckitty.charter.missions.domain.Substep;
import ai.speckitty.charter.missions.domain.SubstepCandidate;
import ai.speckitty.charter.web.DeferredETag;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.json.JsonMapper;

/**
 * The wire bodies of the mission-type reads, the same for a pack and for an activation (#99): a mission type in the
 * Artifact envelope, a step and a skeleton, each linked within its {@link MissionLinks.Scope}. A controller adds the
 * links only its scope has (an activation's {@code artifact}) to the envelope's own.
 */
final class MissionBodies {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private MissionBodies() {}

    /**
     * The envelope's own links: the mission type and the scope's artifacts of its kind.
     *
     * @param scope the scope of the read
     * @param missionTypeId the mission type's id
     * @return {@code self} and {@code collection}, which a controller may add to
     */
    static EnumMap<MissionRelation, Link> envelopeLinks(MissionLinks.Scope scope, String missionTypeId) {
        EnumMap<MissionRelation, Link> own = new EnumMap<>(MissionRelation.class);
        own.put(MissionRelation.SELF, scope.missionType(missionTypeId));
        own.put(MissionRelation.COLLECTION, scope.missionTypes());
        return own;
    }

    /**
     * A mission type in the Artifact envelope, its steps and skeletons linked within the scope.
     *
     * @param view the mission type's view
     * @param packId the pack the envelope names: the pack read, or the pack that holds the winner
     * @param scope the scope of the read
     * @param own the envelope's links
     * @return the envelope
     */
    static Artifact missionType(
            MissionTypeView view, String packId, MissionLinks.Scope scope, EnumMap<MissionRelation, Link> own) {
        ai.speckitty.charter.missions.domain.MissionType type = view.type();
        String missionTypeId = type.localId();
        MissionType wire = new MissionType(
                        missionTypeId,
                        type.schemaVersion().orElseThrow(),
                        type.title(),
                        type.description().orElseThrow(),
                        type.requiresSubstantiveSpec(),
                        type.expectedOutputArtifacts().stream()
                                .map(MissionBodies::output)
                                .toList(),
                        type.requirementKinds().stream()
                                .map(MissionBodies::requirementKind)
                                .toList(),
                        view.definition().guards().stream()
                                .map(guard -> guard(guard, view.definition().pack(), scope))
                                .toList(),
                        view.steps().stream()
                                .map(step -> stepSummary(view, step, scope.step(missionTypeId, step.id())))
                                .toList(),
                        view.skeletons().stream()
                                .map(skeleton -> new MissionSkeletonSummary(
                                        skeleton.name(),
                                        skeleton.path(),
                                        self(scope.servedSkeleton(missionTypeId, skeleton.name()))))
                                .toList())
                .content(type.content().orElse(null))
                .pathConventions(
                        type.pathConventions().map(MissionBodies::conventions).orElse(null))
                .workPackageLifecycle(view.definition()
                        .lifecycle()
                        .map(lifecycle -> lifecycle(lifecycle, view.definition().pack(), scope))
                        .orElse(null));
        return new Artifact(
                        ArtifactKind.MISSION_TYPE.token(),
                        missionTypeId,
                        packId,
                        Artifact.CompletenessEnum.COMPLETE,
                        MissionLinks.wire(own))
                .missionType(wire);
    }

    /**
     * A step, linked to its mission type and the skeleton of each output that names one.
     *
     * @param view the step's view
     * @param scope the scope of the read
     * @return the step
     */
    static MissionStep step(StepView view, MissionLinks.Scope scope) {
        return step(view, scope, scope);
    }

    /**
     * A step, linked to its mission type in the scope of the read, and to the skeleton of each
     * output that names one in the scope that serves the skeletons of the step's version of the type.
     *
     * @param view the step's view
     * @param scope the scope of the read
     * @param skeletons the scope whose skeleton read serves the step's skeletons
     * @return the step
     */
    static MissionStep step(StepView view, MissionLinks.Scope scope, MissionLinks.Scope skeletons) {
        ai.speckitty.charter.missions.domain.MissionStep step = view.step();
        String missionTypeId = view.missionTypeId();
        EnumMap<MissionRelation, Link> own = new EnumMap<>(MissionRelation.class);
        own.put(MissionRelation.SELF, scope.step(missionTypeId, step.id()));
        own.put(MissionRelation.MISSION_TYPE, scope.missionType(missionTypeId));
        return new MissionStep(
                        step.id(),
                        step.title(),
                        view.onDemand(),
                        step.expectedInputArtifacts().stream()
                                .map(MissionBodies::input)
                                .toList(),
                        view.outputs().stream()
                                .map(output -> {
                                    MissionExpectedArtifact artifact = output(output.artifact());
                                    output.skeletonName()
                                            .flatMap(name -> skeletons.servedSkeleton(missionTypeId, name))
                                            .ifPresent(link ->
                                                    artifact.putLinksItem(MissionRelation.SKELETON.wireKey(), link));
                                    return artifact;
                                })
                                .toList(),
                        step.substeps().stream()
                                .map(substep -> substep(substep, view.heldCandidates(), scope))
                                .toList(),
                        MissionLinks.wire(own))
                .description(step.description().orElse(null))
                .role(step.role().orElse(null))
                .modelTier(step.modelTier()
                        .map(tier -> ai.speckitty.charter.api.model.MissionStep.ModelTierEnum.fromValue(tier.token()))
                        .orElse(null))
                .prompt(view.prompt().orElse(null))
                .guidelines(view.guidelines().orElse(null))
                .transitions(
                        view.transitions().map(MissionBodies::stepTransitions).orElse(null))
                .workPackageMoves(moves(step))
                .completesWhen(completesWhen(step));
    }

    private static MissionStepSummary stepSummary(MissionTypeView view, MissionTypeView.StepEntry entry, Link self) {
        Optional<ai.speckitty.charter.missions.domain.MissionStep> step =
                view.type().step(entry.id());
        return new MissionStepSummary(entry.id(), entry.title(), entry.onDemand(), self(Optional.of(self)))
                .transitions(
                        Optional.ofNullable(view.definition().stepTransitions().get(entry.id()))
                                .filter(transitions -> !entry.onDemand())
                                .map(MissionBodies::stepTransitions)
                                .orElse(null))
                .workPackageMoves(step.isPresent() ? moves(step.get()) : null)
                .completesWhen(step.isPresent() ? completesWhen(step.get()) : null);
    }

    private static List<MissionStepTransition> stepTransitions(
            List<ResolvedDefinition.ResolvedStepTransition> transitions) {
        return transitions.stream()
                .map(transition -> new MissionStepTransition()
                        .to(transition.to())
                        .event(transition.event())
                        .guards(entries(transition.guards()))
                        .implicit(transition.implicit()))
                .toList();
    }

    private static @Nullable List<MissionWorkPackageMove> moves(ai.speckitty.charter.missions.domain.MissionStep step) {
        List<MissionWorkPackageMove> moves = step.progression().workPackageMoves().stream()
                .map(move -> new MissionWorkPackageMove().from(move.from()).to(move.to()))
                .toList();
        return moves.isEmpty() ? null : moves;
    }

    private static @Nullable MissionCompletesWhen completesWhen(ai.speckitty.charter.missions.domain.MissionStep step) {
        List<String> states = step.progression().completesWhen();
        return states.isEmpty() ? null : new MissionCompletesWhen().workPackagesIn(states);
    }

    private static MissionWorkPackageLifecycle lifecycle(
            ResolvedDefinition.ResolvedLifecycle resolved, String typePack, MissionLinks.Scope scope) {
        return new MissionWorkPackageLifecycle()
                .ref(resolved.ref())
                .pack(resolved.pack())
                .id(resolved.lifecycle().localId())
                .title(resolved.lifecycle().title())
                .description(resolved.lifecycle().description().orElse(null))
                .initial(resolved.lifecycle().initial())
                .states(resolved.lifecycle().states().stream()
                        .map(state -> new MissionLifecycleState()
                                .id(state.id())
                                .title(state.title())
                                .description(state.description().orElse(null))
                                .terminal(state.isTerminal())
                                .outcome(state.outcome().orElse(null))
                                .incorporation(state.incorporation()
                                        .map(value -> MissionLifecycleState.IncorporationEnum.fromValue(value.id()))
                                        .orElse(null)))
                        .toList())
                .transitions(resolved.transitions().stream()
                        .map(transition -> new MissionLifecycleTransition()
                                .from(transition.from())
                                .to(transition.to())
                                .event(transition.event())
                                .guards(entries(transition.guards()))
                                .actions(transition.actions().stream()
                                        .map(action -> action(action, typePack, scope))
                                        .toList())
                                .authority(transition.authority().orElse(null)))
                        .toList());
    }

    /**
     * An action of a lifecycle edge (ADR-0096 decision 5). A {@code run} links its asset's read in the read's scope, as
     * a guard's asset is linked: under an activation the effective read of the asset, when the pack in force for that id
     * is the pack the action names, and in a pack the pack's own read, which only names the asset when it is the pack's
     * own.
     */
    private static MissionLifecycleAction action(
            ResolvedDefinition.ResolvedAction action, String typePack, MissionLinks.Scope scope) {
        EnumMap<MissionRelation, Link> own = new EnumMap<>(MissionRelation.class);
        boolean underActivation = scope.underActivation();
        if (action.assetId().isPresent()
                && action.linked()
                && (underActivation || action.assetPack().orElseThrow().equals(typePack))) {
            scope.linkArtifact(own, ArtifactKind.ASSET, action.assetId().get());
        }
        return new MissionLifecycleAction()
                .kind(MissionLifecycleAction.KindEnum.fromValue(action.kind().token()))
                .executorAction(action.executorAction()
                        .map(MissionLifecycleAction.ExecutorActionEnum::fromValue)
                        .orElse(null))
                .asset(action.assetId()
                        .map(id -> new MissionActionAsset()
                                .pack(action.assetPack().orElseThrow())
                                .id(id))
                        .orElse(null))
                .event(action.eventType()
                        .map(type -> new MissionActionEvent()
                                .namespace(action.eventNamespace().orElseThrow())
                                .type(type))
                        .orElse(null))
                .config(action.config().map(MissionBodies::json).orElse(null))
                .source(new MissionGuardSource()
                        .kind(MissionGuardSource.KindEnum.fromValue(
                                action.source().kind().token()))
                        .pack(action.source().pack())
                        .id(action.source().id()))
                .links(MissionLinks.wire(own));
    }

    private static List<MissionGuardEntry> entries(List<ResolvedDefinition.ResolvedGuardEntry> entries) {
        return entries.stream()
                .map(entry -> new MissionGuardEntry()
                        .guard(entry.guard())
                        .pack(entry.pack())
                        .config(entry.config().map(MissionBodies::json).orElse(null))
                        .blocking(entry.blocking())
                        .source(new MissionGuardSource()
                                .kind(MissionGuardSource.KindEnum.fromValue(
                                        entry.source().kind().token()))
                                .pack(entry.source().pack())
                                .id(entry.source().id())))
                .toList();
    }

    /**
     * A guard named by the definition. An asset-backed guard whose asset is in its own pack links the read of that
     * asset in the read's scope, as a substep's candidate is linked: under an activation the effective read of the
     * asset, and in a pack the pack's own read, which only names the asset when the guard is the pack's own.
     */
    private static MissionGuard guard(
            ResolvedDefinition.ResolvedGuard resolved, String typePack, MissionLinks.Scope scope) {
        GuardDefinition guard = resolved.guard();
        EnumMap<MissionRelation, Link> own = new EnumMap<>(MissionRelation.class);
        boolean underActivation = scope.underActivation();
        guard.assetId()
                .filter(asset -> underActivation || resolved.pack().equals(typePack))
                .ifPresent(asset -> scope.linkArtifact(own, ArtifactKind.ASSET, asset));
        MissionGuardLimits limits =
                guard.timeoutSeconds().isPresent() || guard.network().isPresent()
                        ? new MissionGuardLimits()
                                .timeoutSeconds(guard.timeoutSeconds().orElse(null))
                                .network(guard.network().orElse(null))
                        : null;
        return new MissionGuard(
                        guard.id(),
                        resolved.pack(),
                        guard.title(),
                        guard.interfaceName(),
                        guard.implementedBy(),
                        MissionLinks.wire(own))
                .description(guard.description().orElse(null))
                .configSchema(guard.configSchema().map(MissionBodies::json).orElse(null))
                .limits(limits)
                .onIndeterminate(guard.onIndeterminate().orElse(null));
    }

    /**
     * A configuration tree as compact JSON text, its keys in authored order: a closed response object admits no open
     * object, so the tree is carried as text, as a styleguide's structural-lint config is.
     */
    private static String json(ConfigValue value) {
        return JSON.writeValueAsString(value.toParsed());
    }

    /**
     * A substep as stored, each delegation candidate the scope holds linked to its reads in the scope
     * ({@link MissionLinks.Scope#linkArtifact}, FR-004).
     */
    private static MissionSubstep substep(Substep substep, Set<HeldArtifact> held, MissionLinks.Scope scope) {
        return new MissionSubstep(
                        substep.id(),
                        substep.description(),
                        substep.inputs().stream()
                                .map(input -> new MissionSubstepInput(input.flag(), input.source(), input.optional()))
                                .toList())
                .command(substep.command().orElse(null))
                .delegatesTo(substep.delegatesTo()
                        .map(delegation -> new MissionSubstepDelegation(
                                delegation.kind().token(),
                                delegation.candidates().stream()
                                        .map(candidate -> substepCandidate(delegation.kind(), candidate, held, scope))
                                        .toList()))
                        .orElse(null))
                .guidance(substep.guidance().orElse(null));
    }

    private static MissionSubstepDelegationCandidate substepCandidate(
            ArtifactKind kind, SubstepCandidate candidate, Set<HeldArtifact> held, MissionLinks.Scope scope) {
        EnumMap<MissionRelation, Link> own = new EnumMap<>(MissionRelation.class);
        if (held.contains(new HeldArtifact(kind, candidate.toString()))) {
            scope.linkArtifact(own, kind, candidate.id());
        }
        return new MissionSubstepDelegationCandidate(candidate.toString(), MissionLinks.wire(own));
    }

    /**
     * A skeleton, linked to its mission type.
     *
     * @param view the skeleton's view
     * @param scope the scope of the read
     * @return the skeleton
     */
    static MissionSkeleton skeleton(SkeletonView view, MissionLinks.Scope scope) {
        EnumMap<MissionRelation, Link> own = new EnumMap<>(MissionRelation.class);
        own.put(MissionRelation.SELF, scope.skeleton(view.missionTypeId(), view.name()));
        own.put(MissionRelation.MISSION_TYPE, scope.missionType(view.missionTypeId()));
        return new MissionSkeleton(
                view.name(),
                view.path(),
                view.missionTypeId(),
                view.encoding() == SkeletonView.Encoding.TEXT
                        ? MissionSkeleton.EncodingEnum.TEXT
                        : MissionSkeleton.EncodingEnum.BASE64,
                view.content(),
                view.sha256(),
                view.size(),
                MissionLinks.wire(own));
    }

    /**
     * A pack-scoped read's {@code 200}: the one fingerprint its read verified, and the pack revision it was read at as
     * its {@code ETag}, a concurrency token and not a cache validator (#487). The tag is put as the body is written
     * ({@link DeferredETag}), after Spring's own {@code If-None-Match} check, so the read takes no
     * {@code If-None-Match} and never answers {@code 304}: its body carries the definition resolved from the packs it
     * depends on (ADR-0089 decision 11), which the revision does not cover.
     *
     * @param read the read
     * @return the response builder
     */
    static ResponseEntity.BodyBuilder ok(PackRead<?> read) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HeaderNames.SOURCE_FINGERPRINT, read.fingerprint());
        DeferredETag.offer(EntityTags.quote(read.revision()));
        return ResponseEntity.ok().headers(headers);
    }

    /**
     * A 200 that carries the one fingerprint its read verified; the caller sets its own tag.
     *
     * @param read the read
     * @return the response builder
     */
    static ResponseEntity.BodyBuilder ok(Fingerprinted<?> read) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HeaderNames.SOURCE_FINGERPRINT, read.fingerprint());
        return ResponseEntity.ok().headers(headers);
    }

    private static Map<String, Link> self(Optional<Link> link) {
        EnumMap<MissionRelation, Link> own = new EnumMap<>(MissionRelation.class);
        link.ifPresent(self -> own.put(MissionRelation.SELF, self));
        return MissionLinks.wire(own);
    }

    /** An expected input as stored. */
    private static MissionExpectedInput input(ExpectedInput input) {
        return new MissionExpectedInput(input.artifactKey(), input.pathPattern(), input.blocking())
                .base(input.base()
                        .map(base -> MissionExpectedInput.BaseEnum.fromValue(base.id()))
                        .orElse(null));
    }

    /** An expected output as stored; its links are the step's to add. */
    private static MissionExpectedArtifact output(ExpectedArtifact artifact) {
        return new MissionExpectedArtifact(
                        artifact.artifactKey(),
                        artifact.artifactClass().token(),
                        artifact.pathPattern(),
                        artifact.blocking())
                .base(artifact.base()
                        .map(base -> MissionExpectedArtifact.BaseEnum.fromValue(base.id()))
                        .orElse(null))
                .templatePath(artifact.templatePath().orElse(null));
    }

    /** A requirement kind as declared: its term as the file writes it, a pack-qualified one kept qualified. */
    private static RequirementKind requirementKind(ai.speckitty.charter.missions.domain.RequirementKind kind) {
        return new RequirementKind(
                kind.prefix(),
                kind.term().toString(),
                RequirementKind.CoverageEnum.fromValue(kind.coverage().token()));
    }

    private static MissionPathConventions conventions(PathConventions conventions) {
        return new MissionPathConventions()
                .workspace(conventions.workspace().orElse(null))
                .tests(conventions.tests().orElse(null))
                .deliverables(conventions.deliverables().orElse(null))
                .documentation(conventions.documentation().orElse(null))
                .data(conventions.data().orElse(null));
    }
}
