package ai.speckitty.charter.missions.infra.packs;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.missions.application.EnhancementInForce;
import ai.speckitty.charter.missions.application.GuardDefinition;
import ai.speckitty.charter.missions.application.HeldArtifact;
import ai.speckitty.charter.missions.application.MissionTypeHolding;
import ai.speckitty.charter.missions.application.MissionTypeNarrowing;
import ai.speckitty.charter.missions.application.PackMissionTypes;
import ai.speckitty.charter.missions.application.PackRead;
import ai.speckitty.charter.missions.application.ResolvedDefinition;
import ai.speckitty.charter.missions.application.StoredFile;
import ai.speckitty.charter.missions.domain.Lifecycle;
import ai.speckitty.charter.missions.domain.MissionType;
import ai.speckitty.charter.packs.application.ArtifactReadService;
import ai.speckitty.charter.packs.application.DefinitionScope;
import ai.speckitty.charter.packs.application.MissionTypeHoldingRead;
import ai.speckitty.charter.packs.application.Revised;
import ai.speckitty.charter.packs.domain.Guard;
import ai.speckitty.charter.packs.domain.GuardImplementation;
import ai.speckitty.charter.packs.domain.GuardLimits;
import ai.speckitty.charter.packs.domain.OnIndeterminate;
import ai.speckitty.charter.packs.domain.Payload;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * The one bean of {@link PackMissionTypes}: it asks the packs slice's composite read
 * ({@link MissionTypeHoldingRead}) and turns its answer into the missions slice's own. The packs rings hold a mission
 * type as a kernel artifact; the pack store binds it to {@link MissionType}, so any other artifact here is a bug, never a
 * refusal.
 */
@Component
public final class PacksMissionTypes implements PackMissionTypes {

    private final MissionTypeHoldingRead reads;

    /**
     * An adapter over the packs slice's composite read.
     *
     * @param reads the composite read of one mission type
     */
    public PacksMissionTypes(MissionTypeHoldingRead reads) {
        this.reads = Objects.requireNonNull(reads, "reads");
    }

    @Override
    public MissionTypeHolding holding(
            PackIdentifier pack,
            String missionTypeId,
            List<EnhancementInForce> enhancements,
            List<PackIdentifier> closure) {
        List<PackIdentifier> enhancing =
                enhancements.stream().map(EnhancementInForce::pack).distinct().toList();
        return holdingOf(reads.holding(pack, missionTypeId, enhancing, closure), pack, missionTypeId, enhancements);
    }

    @Override
    public PackRead<MissionTypeHolding> revised(PackIdentifier pack, String missionTypeId) {
        Revised<MissionTypeHoldingRead.Holding> held = reads.revised(pack, missionTypeId);
        MissionTypeHolding holding = holdingOf(held.value(), pack, missionTypeId, List.of());
        return new PackRead<>(holding, holding.fingerprint(), held.revision().token());
    }

    private static MissionTypeHolding holdingOf(
            MissionTypeHoldingRead.Holding held,
            PackIdentifier pack,
            String missionTypeId,
            List<EnhancementInForce> enhancements) {
        String read = "The read of the mission type " + missionTypeId + " in pack " + pack.value();
        MissionType type = MissionTypeNarrowing.narrowed(held.missionType(), read);
        Map<String, MissionTypeHolding.StepFiles> files = new LinkedHashMap<>();
        held.stepFiles()
                .forEach((step, stored) -> files.put(
                        step, new MissionTypeHolding.StepFiles(stored(stored.prompt()), stored(stored.guidelines()))));
        return new MissionTypeHolding(
                type,
                held.skeletons().stream()
                        .map(template -> MissionTypeHolding.StoredSkeleton.ofTemplate(
                                template.localId(),
                                type.localId(),
                                StoredFile.of(template.content().bytes()),
                                read))
                        .toList(),
                files,
                held.fingerprint(),
                ownCandidates(type, held.packName()),
                definitionOf(type, held, enhancements, read));
    }

    /**
     * The type's definition, resolved in the scope the packs slice read with it (ADR-0089 decisions 10 and 11). A
     * reference that no longer resolves, though the pack's registration judged it, is {@code pack_unreadable}: the read
     * serves no partial definition.
     */
    private static ResolvedDefinition definitionOf(
            MissionType type, MissionTypeHoldingRead.Holding held, List<EnhancementInForce> enhancements, String read) {
        DefinitionScope scope = held.scope();
        String typePack = held.packName();
        Optional<Map.Entry<String, Lifecycle>> lifecycle = type.workPackageLifecycle()
                .flatMap(named -> scope.find(
                        typePack,
                        named.lifecycle().pack(),
                        ArtifactKind.LIFECYCLE,
                        named.lifecycle().id()))
                .map(found -> Map.entry(found.pack(), lifecycleOf(found.artifact(), read)));
        ResolvedDefinition.GuardLookup guards =
                (writer, reference) -> scope.find(writer, reference.pack(), ArtifactKind.GUARD, reference.id())
                        .map(found -> new ResolvedDefinition.ResolvedGuard(found.pack(), guardOf(found, read)));
        try {
            ResolvedDefinition.EventLookup events =
                    (writer, event) -> scope.event(writer, event.namespace(), event.type())
                            .map(entry -> Map.entry(entry.namespace(), entry.type()));
            return ResolvedDefinition.of(
                    type,
                    typePack,
                    lifecycle,
                    guards,
                    events,
                    enhancements.stream().map(EnhancementInForce::guards).toList());
        } catch (ResolvedDefinition.Unresolved unresolved) {
            throw new CharterRefusal(
                    RefusalCode.PACK_UNREADABLE,
                    read + " cannot serve its definition: " + unresolved.getMessage() + ".",
                    unresolved);
        }
    }

    private static Lifecycle lifecycleOf(CharterArtifact artifact, String read) {
        if (artifact instanceof Lifecycle lifecycle) {
            return lifecycle;
        }
        throw new IllegalStateException(read + " holds lifecycle:" + artifact.localId() + " as a "
                + artifact.getClass().getName() + ", not a lifecycle.");
    }

    /**
     * A guard as the missions slice serves it. Its asset is named only when it is in the guard's own pack, whose read
     * a link can name; one written with another pack's name is served in {@code implementedBy} alone.
     */
    private static GuardDefinition guardOf(DefinitionScope.Found found, String read) {
        if (!(found.artifact() instanceof Guard guard)) {
            throw new IllegalStateException(
                    read + " holds guard:" + found.artifact().localId() + " as a "
                            + found.artifact().getClass().getName() + ", not a guard.");
        }
        Optional<String> asset = guard.implementation() instanceof GuardImplementation.AssetBacked backed
                        && backed.pack().map(found.pack()::equals).orElse(true)
                ? Optional.of(backed.assetId())
                : Optional.empty();
        return new GuardDefinition(
                guard.localId(),
                guard.title(),
                guard.description(),
                guard.interfaceName(),
                guard.implementation().spelling(),
                asset,
                guard.configSchema(),
                guard.limits().flatMap(GuardLimits::timeoutSeconds),
                guard.limits().flatMap(GuardLimits::network),
                guard.onIndeterminate().map(OnIndeterminate::token));
    }

    /**
     * The candidates of the type's substeps that the pack holds, of a kind the pack-scoped artifact read serves, each by
     * its kind and the candidate as written: one written bare or with the pack's own name, which the pack's load has
     * resolved in the pack (FR-005). One written with another pack's name is resolved in a closure, which a
     * pack-scoped read does not have, so it is not held here, even when the pack holds an artifact of the same id.
     */
    private static Set<HeldArtifact> ownCandidates(MissionType type, String packName) {
        List<ArtifactKind> listed = ArtifactReadService.listed();
        return Stream.concat(type.steps().stream(), type.onDemandSteps().stream())
                .flatMap(step -> step.substeps().stream())
                .flatMap(substep -> substep.delegatesTo().stream())
                .filter(delegation -> listed.contains(delegation.kind()))
                .flatMap(delegation -> delegation.candidates().stream()
                        .filter(candidate ->
                                candidate.packName().map(packName::equals).orElse(true))
                        .map(candidate -> new HeldArtifact(delegation.kind(), candidate.toString())))
                .collect(Collectors.toUnmodifiableSet());
    }

    private static Optional<StoredFile> stored(Optional<Payload> payload) {
        return payload.map(bytes -> StoredFile.of(bytes.bytes()));
    }
}
