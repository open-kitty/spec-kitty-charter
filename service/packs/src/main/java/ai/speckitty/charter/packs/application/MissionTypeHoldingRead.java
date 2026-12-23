package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.domain.PackCatalogRepository;
import ai.speckitty.charter.packs.domain.PackCompanionFiles;
import ai.speckitty.charter.packs.domain.PackDescriptorRepository;
import ai.speckitty.charter.packs.domain.PackRepository;
import ai.speckitty.charter.packs.domain.Template;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * What a pack holds of one mission type, in one verified read (#99): the type itself, the skeletons under its
 * {@code templates/} directory, and the stored bytes of each step's prompt and guidelines files. The missions slice builds its mission-type, step and skeleton reads from it, so
 * a read and its links name the same inputs, and the fingerprint it carries is the one those inputs give.
 *
 * <p>The packs rings cannot name the missions domain, so the type is held as a {@link CharterArtifact} and its step
 * files come from the {@link PackCompanionFiles} port, read between the read's two digests.
 *
 * <p>The pack is judged first, as the generic item read judges it: an identifier no configured pack answers to is
 * {@link RefusalCode#PACK_NOT_FOUND}, and a configured pack without a readable {@code pack.yaml} is
 * {@link RefusalCode#PACK_UNREADABLE}. Then a type the pack does not hold is
 * {@link RefusalCode#MISSION_TYPE_NOT_FOUND}.
 */
@Service
public final class MissionTypeHoldingRead {

    private static final String STALE = "The inputs changed while the mission type was read; read it again.";

    private final PackRepository packs;
    private final PackDescriptorRepository descriptors;
    private final ConsistentRead read;
    private final PackCompanionFiles companions;
    private final PackRevisions revisions;
    private final PackCatalogRepository catalog;

    /**
     * What one pack holds of one mission type, read at one fingerprint.
     *
     * @param missionType the mission type, an artifact of kind {@code mission_type}
     * @param skeletons the templates under the type's {@code templates/} directory, by id in code-point order
     * @param stepFiles the stored prompt and guidelines files of each step, by step id
     * @param fingerprint the source fingerprint the read verified
     * @param packName the name the pack's descriptor declares
     * @param scope the lifecycles and guards the type's definition may name (ADR-0089 decisions 10 and 11): those of the
     *     pack's dependency closure among the registered packs, and of each enhancing pack's
     */
    public record Holding(
            CharterArtifact missionType,
            List<Template> skeletons,
            Map<String, PackCompanionFiles.StepFiles> stepFiles,
            String fingerprint,
            String packName,
            DefinitionScope scope) {

        /**
         * A holding, its lists and map copied.
         *
         * @param missionType the mission type
         * @param skeletons its skeletons
         * @param stepFiles its step files
         * @param fingerprint the verified fingerprint
         * @param packName the name the pack's descriptor declares, which a candidate written with it names the pack by
         */
        public Holding {
            Objects.requireNonNull(missionType, "missionType");
            skeletons = List.copyOf(skeletons);
            stepFiles = Map.copyOf(stepFiles);
            Objects.requireNonNull(fingerprint, "fingerprint");
            Objects.requireNonNull(packName, "packName");
            Objects.requireNonNull(scope, "scope");
        }

        /**
         * A holding whose definition scope holds no pack.
         *
         * @param missionType the mission type
         * @param skeletons its skeletons
         * @param stepFiles its step files
         * @param fingerprint the verified fingerprint
         * @param packName the name the pack's descriptor declares
         */
        public Holding(
                CharterArtifact missionType,
                List<Template> skeletons,
                Map<String, PackCompanionFiles.StepFiles> stepFiles,
                String fingerprint,
                String packName) {
            this(missionType, skeletons, stepFiles, fingerprint, packName, DefinitionScope.EMPTY);
        }
    }

    /**
     * A read over the pack ports.
     *
     * @param packs the port that loads a pack aggregate
     * @param descriptors the port that reads a pack's descriptor, judged before the type
     * @param read the verifier that digests the inputs before and after the read
     * @param companions the port that reads the stored step files of a mission type
     * @param revisions the pack revision, read inside the verified read of a pack-scoped read for its {@code ETag}
     * @param catalog the registered packs, among which a definition's references to other packs resolve
     */
    @Autowired
    public MissionTypeHoldingRead(
            PackRepository packs,
            PackDescriptorRepository descriptors,
            ConsistentRead read,
            PackCompanionFiles companions,
            PackRevisions revisions,
            PackCatalogRepository catalog) {
        this.packs = Objects.requireNonNull(packs, "packs");
        this.descriptors = Objects.requireNonNull(descriptors, "descriptors");
        this.read = Objects.requireNonNull(read, "read");
        this.companions = Objects.requireNonNull(companions, "companions");
        this.revisions = Objects.requireNonNull(revisions, "revisions");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    /**
     * A read with no registered packs beyond the one read: a definition's references resolve in that pack alone.
     *
     * @param packs the port that loads a pack aggregate
     * @param descriptors the port that reads a pack's descriptor
     * @param read the verifier
     * @param companions the step files port
     * @param revisions the pack revision
     */
    public MissionTypeHoldingRead(
            PackRepository packs,
            PackDescriptorRepository descriptors,
            ConsistentRead read,
            PackCompanionFiles companions,
            PackRevisions revisions) {
        this(packs, descriptors, read, companions, revisions, List::of);
    }

    /**
     * What a pack holds of one mission type.
     *
     * @param pack the pack's identity
     * @param missionTypeId the mission type's id
     * @return the type, its skeletons and its step files, with the verified fingerprint
     * @throws CharterRefusal with {@link RefusalCode#PACK_NOT_FOUND} when no configured pack has this identifier, with
     *     {@link RefusalCode#PACK_UNREADABLE} when the pack has no readable {@code pack.yaml} or a file cannot be read,
     *     with {@link RefusalCode#MISSION_TYPE_NOT_FOUND} when the pack holds no such type, or with
     *     {@link RefusalCode#STALE_INPUT} when the inputs changed while it was read
     */
    public Holding holding(PackIdentifier pack, String missionTypeId) {
        return holding(pack, missionTypeId, List.of(), List.of());
    }

    /**
     * What a pack holds of one mission type, with the definition scope widened by the packs of the step enhancements in
     * force under an activation, whose added lifecycle guards resolve in their own packs (ADR-0089 decision 11).
     *
     * @param pack the pack's identity
     * @param missionTypeId the mission type's id
     * @param enhancing the configured packs of the enhancements in force that add lifecycle guards
     * @param closure the configured packs of the activation's composed closure, among which a reference to another
     *     pack resolves; empty for the registered packs (a pack-scoped read)
     * @return the holding
     * @throws CharterRefusal as {@link #holding(PackIdentifier, String)} does
     */
    public Holding holding(
            PackIdentifier pack, String missionTypeId, List<PackIdentifier> enhancing, List<PackIdentifier> closure) {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(missionTypeId, "missionTypeId");
        Objects.requireNonNull(enhancing, "enhancing");
        Objects.requireNonNull(closure, "closure");
        ConsistentRead.Verified<Held> verified = read.read(STALE, () -> load(pack, missionTypeId, enhancing, closure));
        return holdingOf(verified.value(), verified.fingerprint());
    }

    /**
     * What a pack holds of one mission type with the pack revision it was read at, for a pack-scoped read's body and
     * {@code ETag}: both are taken inside the one verified read, so they name the same state. Only the pack-scoped
     * reads ask for it; a read under an activation answers its own tag and never computes a pack revision.
     *
     * @param pack the pack's identity
     * @param missionTypeId the mission type's id
     * @return the holding, with the verified fingerprint, and the pack's revision
     * @throws CharterRefusal as {@link #holding(PackIdentifier, String)} does
     */
    public Revised<Holding> revised(PackIdentifier pack, String missionTypeId) {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(missionTypeId, "missionTypeId");
        ConsistentRead.Verified<Revised<Held>> verified = read.read(
                STALE,
                () -> new Revised<>(load(pack, missionTypeId, List.of(), List.of()), revisions.currentRevision(pack)));
        Revised<Held> held = verified.value();
        return new Revised<>(holdingOf(held.value(), verified.fingerprint()), held.revision());
    }

    private Held load(
            PackIdentifier pack, String missionTypeId, List<PackIdentifier> enhancing, List<PackIdentifier> closure) {
        if (descriptors.find(pack).isEmpty()) {
            throw new CharterRefusal(RefusalCode.PACK_UNREADABLE, "pack " + pack.value() + " has no pack.yaml");
        }
        Pack held = packs.load(pack);
        CharterArtifact type = held.artifacts(ArtifactKind.MISSION_TYPE).stream()
                .filter(candidate -> candidate.localId().equals(missionTypeId))
                .findFirst()
                .orElseThrow(() -> new CharterRefusal(
                        RefusalCode.MISSION_TYPE_NOT_FOUND,
                        "Pack " + pack.value() + " has no mission type " + missionTypeId + "."));
        List<Template> skeletons = held.templates().stream()
                .filter(template -> template.missionType().equals(Optional.of(missionTypeId)))
                .sorted(Comparator.comparing(Template::localId, MissionTypeHoldingRead::byCodePoint))
                .toList();
        List<PackIdentifier> starts = new ArrayList<>(List.of(pack));
        enhancing.stream().filter(other -> !starts.contains(other)).forEach(starts::add);
        return new Held(
                type,
                skeletons,
                companions.stepFiles(pack, type),
                held.descriptor().name(),
                DefinitionScope.read(starts, closure, Map.of(pack, held), catalog, descriptors, packs));
    }

    private static Holding holdingOf(Held held, String fingerprint) {
        return new Holding(held.type(), held.skeletons(), held.files(), fingerprint, held.packName(), held.scope());
    }

    /** What the verified read loaded, before it carries its fingerprint. */
    private record Held(
            CharterArtifact type,
            List<Template> skeletons,
            Map<String, PackCompanionFiles.StepFiles> files,
            String packName,
            DefinitionScope scope) {}

    /** Code-point order, which {@link String#compareTo} is not beyond the Basic Multilingual Plane. */
    private static int byCodePoint(String left, String right) {
        return Arrays.compare(left.codePoints().toArray(), right.codePoints().toArray());
    }
}
