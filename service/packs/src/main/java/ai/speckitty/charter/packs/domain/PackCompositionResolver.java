package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackOverride;
import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import ai.speckitty.charter.kernel.domain.PackUlid;
import ai.speckitty.charter.kernel.domain.Pep440Range;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.rules.DescriptorChecks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Resolves one compose: the configured packs plus their descriptors become an ordered closure, dependencies before the
 * packs that need them. One compose is one {@code depends_on} and {@code parent_pack} closure rooted at the packs it is
 * given (an activation's {@code packs}, or one configured pack; rulings B3-1 to B3-4, #704); a shared dependency
 * appears once; a broken graph is refused with the pack that broke it named (ADR-0048 decision 10, ADR-0053 decisions
 * 4, 7, 8 and 9). Precedence between the holders of one id follows what the packs build on ({@code depends_on} and
 * {@code parent_pack}) and their explicit {@code overrides} entries, never a pack's label or place (ADR-0095).
 *
 * <p>The resolver is a pure function: it reads what it is given, orders it and refuses, and it touches no repository.
 * That keeps it testable without a filesystem and lets the offering read stay the one verified read.
 */
public final class PackCompositionResolver {

    /**
     * The merge order the resolver seeds its queue with and breaks ties in: by configured id in code-point order, so a
     * supplementary character sorts after {@code U+FB01}, as no UTF-16 order does (C5). It is the offering's order:
     * dependencies come first, and packs no dependency relates stay in this order. It names packs in refusals and
     * orders lists; it decides no precedence (ADR-0095).
     */
    private static final Comparator<PackUnderResolution> STABLE_ORDER = Comparator.comparing(
            (PackUnderResolution entry) ->
                    entry.configured().id().value().codePoints().toArray(),
            Arrays::compare);

    private PackCompositionResolver() {}

    /**
     * One configured pack with what the offering read already holds.
     *
     * @param configured the configured pack
     * @param descriptor what its {@code pack.yaml} states
     * @param changedArtifacts the artifacts its graph documents say it changes (an {@code overrides} relation on the
     *     artifact; an {@code enhances} relation is additive and changes nothing, A14); empty when they name none
     * @param referableArtifacts what a reference can name in the pack ({@link PackCompositionFacts#referable()}: its
     *     artifact files and the mission type steps its graph documents declare), as bare URNs; empty when none
     * @param heldTerms the terms the pack's glossary contexts hold, as bare URNs ({@code term:<context-id>/<term-id>});
     *     empty when it holds none
     */
    public record PackUnderResolution(
            ConfiguredPack configured,
            PackDescriptor descriptor,
            List<String> changedArtifacts,
            List<String> referableArtifacts,
            Set<String> heldTerms) {

        /**
         * Checks the fields.
         *
         * @param configured the configured pack
         * @param descriptor its descriptor
         * @param changedArtifacts the artifacts it changes
         * @param referableArtifacts the artifacts it holds
         * @param heldTerms the terms it holds
         */
        public PackUnderResolution {
            Objects.requireNonNull(configured, "configured");
            Objects.requireNonNull(descriptor, "descriptor");
            Objects.requireNonNull(changedArtifacts, "changedArtifacts");
            Objects.requireNonNull(referableArtifacts, "referableArtifacts");
            Objects.requireNonNull(heldTerms, "heldTerms");
            changedArtifacts = List.copyOf(changedArtifacts);
            referableArtifacts = List.copyOf(referableArtifacts);
            heldTerms = Set.copyOf(heldTerms);
        }

        /**
         * A pack under resolution whose glossary contexts hold no term.
         *
         * @param configured the configured pack
         * @param descriptor its descriptor
         * @param changedArtifacts the artifacts it changes
         * @param referableArtifacts the artifacts it holds
         */
        public PackUnderResolution(
                ConfiguredPack configured,
                PackDescriptor descriptor,
                List<String> changedArtifacts,
                List<String> referableArtifacts) {
            this(configured, descriptor, changedArtifacts, referableArtifacts, Set.of());
        }

        /**
         * The pack's descriptor identity, the key the closure's indexes use: the {@code pack_id} its descriptor declares,
         * which the descriptor read checked against the descriptor schema.
         *
         * @return the descriptor's {@code pack_id}
         * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when the descriptor's {@code pack_id}
         *     is no ULID
         */
        public PackUlid descriptorId() {
            return new PackUlid(descriptor.packId());
        }

        /**
         * Whether the pack holds what a bare URN names: the one answer, from the lists the pack was read with. A term
         * ({@code term:<context-id>/<term-id>}) is an item of its glossary context, not an artifact (ADR-0049 decision
         * 3), so the pack holds it when it holds the context and the context holds the term. A reference of a kind the
         * pack holds no artifacts of is held by no pack, so it fails open to nothing.
         *
         * @param urn the bare URN text, {@code <kind>:<id>}
         * @return {@code true} when the pack's held artifacts, or for a term its held context, name it
         */
        public boolean holds(String urn) {
            return Urn.parse(urn)
                    .map(parsed -> PackCompositionFacts.holds(referableArtifacts, heldTerms, parsed))
                    .orElseGet(() -> referableArtifacts.contains(urn));
        }

        /**
         * A pack under resolution whose graphs name artifacts it changes and that holds no artifact of its own.
         *
         * @param configured the configured pack
         * @param descriptor its descriptor
         * @param changedArtifacts the artifacts it changes
         */
        public PackUnderResolution(
                ConfiguredPack configured, PackDescriptor descriptor, List<String> changedArtifacts) {
            this(configured, descriptor, changedArtifacts, List.of());
        }

        /**
         * A pack under resolution whose graphs name no refined artifact.
         *
         * @param configured the configured pack
         * @param descriptor its descriptor
         */
        public PackUnderResolution(ConfiguredPack configured, PackDescriptor descriptor) {
            this(configured, descriptor, List.of());
        }
    }

    /**
     * Why a compose cannot be served. Each reason names the pack that broke the graph, so a refusal is actionable.
     */
    public enum Failure {
        /** A dependency edge closes a cycle, including a pack that depends on itself. */
        CYCLE(RefusalCode.PACK_DEPENDENCY_CYCLE),
        /** A dependency names a pack id no configured pack declares. */
        UNKNOWN_DEPENDENCY(RefusalCode.PACK_DEPENDENCY_UNKNOWN),
        /** The held version fits no declared range for that pack. */
        OUT_OF_RANGE(RefusalCode.PACK_DEPENDENCY_OUT_OF_RANGE),
        /** A {@code parent_pack} names an id no configured pack declares. */
        PARENT_UNRESOLVED(RefusalCode.PACK_PARENT_UNRESOLVED),
        /** Two packs in the compose declare the same name. */
        NAME_CONFLICT(RefusalCode.PACK_NAME_CONFLICT),
        /** Two configured packs declare the same {@code pack_id}. */
        DUPLICATE_ID(RefusalCode.PACK_DUPLICATE_ID),
        /**
         * Holders, or changers, of one artifact that none builds on all of and no counting settlement settles, or
         * whose maximal settlers disagree ({@link PackCompositionResolver#settle}); a holder that redefines a copy of a
         * pack it builds on without a replacement entry; or an {@code overrides} entry that cannot stand (ADR-0095).
         */
        SIBLING_CONFLICT(RefusalCode.PACK_SIBLING_CONFLICT),
        /** A bare reference resolves only in another pack of the compose; the refusal names the holding pack. */
        REFERENCE_UNQUALIFIED(RefusalCode.PACK_REFERENCE_UNQUALIFIED),
        /** A pack-qualified reference names a pack outside the referring pack's {@code depends_on} closure; the refusal names the missing pack. */
        REFERENCE_PACK_MISSING(RefusalCode.PACK_REFERENCE_PACK_MISSING),
        /** A pack-qualified reference names a pack of the closure, and that pack does not hold the artifact. */
        REFERENCE_ARTIFACT_MISSING(RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING);

        private final RefusalCode code;

        Failure(RefusalCode code) {
            this.code = code;
        }

        /**
         * The refusal code the contract serves for this reason: the one mapping from a failure to a code.
         *
         * @return the code
         */
        public RefusalCode code() {
            return code;
        }
    }

    /**
     * A refused compose: the reason and the packs it names, the pack that broke the graph first. Each pack is named
     * by its descriptor {@code pack_id}, its configured id and its {@code name}, so a client never has to tell a name
     * from an id.
     */
    public static final class Refusal extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /** Why the compose cannot be served. */
        private final Failure failure;

        /** The packs the refusal names, the violating pack first; never empty. */
        private final transient List<RefusalPack> packs;

        /** The packs an edge names and no configured pack declares; empty for any other failure. */
        private final transient List<PackUlid> missingPacks;

        /**
         * A refusal.
         *
         * @param failure why the compose cannot be served
         * @param packs the packs the refusal names, the pack that broke the graph first
         * @param detail what the caller needs to read
         */
        public Refusal(Failure failure, List<RefusalPack> packs, String detail) {
            this(failure, packs, detail, List.of());
        }

        /** A refusal of an edge that names packs no configured pack declares. */
        private Refusal(Failure failure, List<RefusalPack> packs, String detail, List<PackUlid> missingPacks) {
            super(detail);
            this.missingPacks = List.copyOf(missingPacks);
            this.failure = Objects.requireNonNull(failure, "failure");
            this.packs = List.copyOf(Objects.requireNonNull(packs, "packs"));
            if (this.packs.isEmpty()) {
                throw new IllegalArgumentException("a refusal names the pack that broke the graph");
            }
        }

        /**
         * Why the compose cannot be served.
         *
         * @return the reason
         */
        public Failure failure() {
            return failure;
        }

        /**
         * The packs the refusal names, the pack that broke the graph first.
         *
         * @return the packs, each with its descriptor {@code pack_id} and {@code name}
         */
        public List<RefusalPack> packs() {
            return packs;
        }

        /**
         * The pack that broke the graph.
         *
         * @return the id it is registered under
         */
        public PackIdentifier packId() {
            return packs.getFirst().packId();
        }

        /**
         * The wire refusal this one projects onto: the failure's code, the detail and the packs it names.
         *
         * @return the refusal to throw out of a read
         */
        public CharterRefusal toCharterRefusal() {
            return CharterRefusal.of(failure.code(), detail(), packs, List.of(), List.of(), missingPacks);
        }

        /**
         * The fault this refusal is in a closure: the failure's code, the detail and the packs it names, about the first
         * pack it names (R-o). The one factory of a resolver refusal's fault, which the offering's compose phases, the
         * edge index and {@link #referenceFaultsOf} read (#614).
         *
         * @return the fault
         */
        public ClosureFault toFault() {
            return toFault(ClosureFault.RULE);
        }

        /**
         * The fault this refusal is in a closure under the rule of the phase that found it: the failure's code, the
         * detail and the packs it names, about the first pack it names (R-o).
         *
         * @param rule the phase's rule name
         * @return the fault
         */
        public ClosureFault toFault(String rule) {
            return ClosureFault.of(PackOrigins.firstOf(packs), rule, failure.code(), detail(), packs)
                    .withMissingPacks(missingPacks);
        }

        /**
         * What the caller needs to read; never null.
         *
         * @return the detail
         */
        public String detail() {
            return Objects.requireNonNull(getMessage(), "detail");
        }
    }

    /**
     * Resolves the compose: the first of its {@linkplain #faults faults} refuses it.
     *
     * @param packs the configured packs with their descriptors
     * @return the closure, dependencies first, each pack once
     * @throws Refusal the first fault {@link #faults} collects, when the graph cannot be served
     * @throws IllegalStateException when a descriptor is not well formed: the resolver decides the graph, not a
     *     descriptor, so a pack whose {@code pack_version} is no PEP 440 version or whose {@code depends_on} range is
     *     no specifier set is {@code pack_unreadable} at the read ({@link DescriptorChecks#faults}, the one
     *     predicate), and never reaches here
     */
    public static List<PackUnderResolution> resolve(List<PackUnderResolution> packs) {
        Composition composition = compose(packs);
        refuseFirst(composition.faults());
        return composition.order();
    }

    /**
     * Every composition fault of a set of packs (#554, FR-003), each with the packs it names, in the order the
     * resolver judges them: every duplicate {@code pack_id}, every duplicate name, every pair of disjoint ranges, then
     * pack by pack in the stable order its dependencies (a pack that depends on itself, an unknown pack, a version out of
     * range) and its parent (itself, an unknown pack), then every dependency cycle (C6). Only over an acyclic closure
     * are the per-id rules judged after them (ADR-0095): every {@code overrides} entry that cannot stand, then every
     * contest of the packs that change an artifact, then, per held artifact, every bare redefinition and every
     * contest of its holders. The first is the refusal {@link #resolve} throws. A fault leaves the rest judged: a later check reads the first holder of a
     * duplicated {@code pack_id}, and an edge to the pack itself or to a pack no one declares orders nothing.
     *
     * @param packs the configured packs with their descriptors
     * @return the faults; empty when the compose resolves
     * @throws IllegalStateException when a descriptor is not well formed, as {@link #resolve} refuses it
     */
    public static List<Refusal> faults(List<PackUnderResolution> packs) {
        return compose(packs).faults();
    }

    /**
     * {@link #faults(List)}, reading each pack's declared mutability policy, so that a contest no settlement counts for
     * says when no settlement could pass integrity either (DC-5), as the offering's compose says it: pack-doctor and the
     * offering give one remedy for one closure.
     *
     * @param packs the configured packs with their descriptors
     * @param policyOf each pack's declared mutability policy
     * @return the faults; empty when the compose resolves
     * @throws IllegalStateException when a descriptor is not well formed, as {@link #resolve} refuses it
     */
    public static List<Refusal> faults(
            List<PackUnderResolution> packs, Function<PackUnderResolution, MutabilityPolicySource> policyOf) {
        Objects.requireNonNull(policyOf, "policyOf");
        return compose(packs, Optional.of(policyOf)).faults();
    }

    /**
     * Throws the first of a set of faults, as a caller that answers one refusal needs. The offering answers every fault
     * of a phase instead (#556, FR-006).
     *
     * @param faults the faults, in the order they were judged
     * @throws Refusal the first, when there is one
     */
    public static void refuseFirst(List<Refusal> faults) {
        if (!faults.isEmpty()) {
            throw faults.getFirst();
        }
    }

    /**
     * The packs of a set in merge order, whether or not the set resolves: the order {@link #resolve} returns, then the
     * packs it could not place (a cycle, what lies downstream of one, a second holder of a {@code pack_id}) in the
     * stable order. For a set that resolves it is the resolved order. A judgement that needs an order without
     * refusing first, as the preset phase of {@code CLOSURE} does, reads the packs in this one.
     *
     * @param packs the configured packs with their descriptors
     * @return every pack once, in merge order
     * @throws IllegalStateException when a descriptor is not well formed, as {@link #resolve} refuses it
     */
    public static List<PackUnderResolution> mergeOrder(List<PackUnderResolution> packs) {
        Composition composition = compose(packs);
        List<PackUnderResolution> unplaced = new ArrayList<>(composition.stable());
        composition.order().forEach(unplaced::remove);
        List<PackUnderResolution> merged = new ArrayList<>(composition.order());
        merged.addAll(unplaced);
        return List.copyOf(merged);
    }

    /**
     * What one judgement of a compose found: its faults, the order of the packs it could place, and every pack in the
     * stable order.
     */
    private record Composition(
            List<Refusal> faults, List<PackUnderResolution> order, List<PackUnderResolution> stable) {}

    private static Composition compose(List<PackUnderResolution> packs) {
        return compose(packs, Optional.empty());
    }

    /** A supplier that asks {@code supplier} once, when first asked. */
    private static <T> Supplier<T> memoized(Supplier<T> supplier) {
        List<T> held = new ArrayList<>(1);
        return () -> {
            if (held.isEmpty()) {
                held.add(supplier.get());
            }
            return held.getFirst();
        };
    }

    /**
     * The compose; with {@code policyOf}, a contest no settlement counts for says when none could pass integrity (DC-5).
     */
    private static Composition compose(
            List<PackUnderResolution> packs, Optional<Function<PackUnderResolution, MutabilityPolicySource>> policyOf) {
        Objects.requireNonNull(packs, "packs");
        Objects.requireNonNull(policyOf, "policyOf");
        for (PackUnderResolution pack : packs) {
            List<DescriptorChecks.Fault> faults =
                    DescriptorChecks.faults(pack.descriptor().name(), pack.descriptor());
            if (!faults.isEmpty()) {
                throw new IllegalStateException("the resolver takes only well-formed descriptors, and "
                        + faults.getFirst().detail());
            }
        }
        List<PackUnderResolution> ordered = new ArrayList<>(packs);
        ordered.sort(STABLE_ORDER);

        List<Refusal> faults = new ArrayList<>(duplicateIds(ordered));
        Map<String, PackUnderResolution> byId = firstById(ordered);
        faults.addAll(nameConflicts(ordered));
        faults.addAll(disjointRanges(ordered, byId));
        Map<String, List<String>> edges = new LinkedHashMap<>();
        for (PackUnderResolution pack : ordered) {
            List<String> placedAfter = new ArrayList<>();
            faults.addAll(dependenciesOf(pack, byId, placedAfter));
            // The first holder of a pack_id is the one the compose places, as byId names it.
            edges.putIfAbsent(pack.descriptor().packId(), placedAfter);
        }
        Set<String> seen = new HashSet<>();
        List<PackUnderResolution> distinct = ordered.stream()
                .filter(pack -> seen.add(pack.descriptor().packId()))
                .toList();
        OrderAndCycles ordering = orderAndCycles(distinct, byId, edges);
        faults.addAll(ordering.cycles());
        if (faults.stream().noneMatch(fault -> fault.failure() == Failure.CYCLE)) {
            // The per-id rules are defined only over an acyclic closure (C6 first), a pack that depends on itself
            // included: a twin pack_id is read as its first holder here too, so one cause is reported once.
            // The policies are read only when a contest no settlement counts for asks whether one could pass (DC-5).
            List<PackUnderResolution> placed = ordering.order();
            faults.addAll(perIdFaults(
                    distinct,
                    memoized(() -> new PerPackPolicy(policyOf.map(read -> ScopedPolicies.of(placed, read))
                            .orElseGet(Map::of)))));
        }
        return new Composition(List.copyOf(faults), ordering.order(), List.copyOf(ordered));
    }

    /**
     * A rooted compose with every fault, not the first (#556, FR-006): the closure's merge order, and every composition
     * fault of the closure, in {@link #faults}' order.
     *
     * @param order the closure in merge order; meaningful only when there is no fault
     * @param faults every composition fault of the closure; empty when it resolves
     */
    public record Rooted(List<PackUnderResolution> order, List<Refusal> faults) {

        /**
         * Copies the lists.
         *
         * @param order the closure in merge order
         * @param faults the faults
         */
        public Rooted {
            order = List.copyOf(order);
            faults = List.copyOf(faults);
        }
    }

    /**
     * The compose rooted at a set of configured packs (#360), with every composition fault of its closure (#556,
     * FR-006): every check {@link #resolve} runs, over the {@linkplain PackGraph#compositionClosure composition
     * closure} of the roots only, so a pack outside it is never judged. A duplicate {@code pack_id} or {@code name}
     * outside the closure is no fault; one inside it is, naming both holders, because every pack declaring an id of the
     * closure is selected. A {@code depends_on} or {@code parent_pack} target no available pack declares stays missing,
     * and is a fault as {@link #resolve} refuses it. With every available pack a root, the order and the faults are
     * those of {@link #faults}. The offering refuses the phase with all of them; a caller that answers one refusal
     * takes {@link #refuseFirst}.
     *
     * @param available the configured packs with their descriptors
     * @param roots the configured identifiers the compose is rooted at
     * @return the closure in merge order and its faults
     * @throws IllegalArgumentException when a root names no available pack
     */
    public static Rooted composeRooted(List<PackUnderResolution> available, Collection<PackIdentifier> roots) {
        return composeRooted(available, roots, Optional.empty());
    }

    /**
     * {@link #composeRooted(List, Collection)}, reading each pack's declared mutability policy, so that a contest no
     * settlement counts for says when no settlement could pass integrity either (DC-5; design section 3 step 5).
     *
     * @param available the configured packs with their descriptors
     * @param roots the configured identifiers the compose is rooted at
     * @param policyOf each pack's declared mutability policy
     * @return the closure in merge order and its faults
     * @throws IllegalArgumentException when a root names no available pack
     */
    public static Rooted composeRooted(
            List<PackUnderResolution> available,
            Collection<PackIdentifier> roots,
            Function<PackUnderResolution, MutabilityPolicySource> policyOf) {
        Objects.requireNonNull(policyOf, "policyOf");
        return composeRooted(available, roots, Optional.of(policyOf));
    }

    private static Rooted composeRooted(
            List<PackUnderResolution> available,
            Collection<PackIdentifier> roots,
            Optional<Function<PackUnderResolution, MutabilityPolicySource>> policyOf) {
        Objects.requireNonNull(available, "available");
        Objects.requireNonNull(roots, "roots");
        Map<String, PackUnderResolution> firstByPackId = new LinkedHashMap<>();
        Map<PackIdentifier, String> packIdByConfigured = new HashMap<>();
        for (PackUnderResolution pack : available) {
            firstByPackId.putIfAbsent(pack.descriptor().packId(), pack);
            packIdByConfigured.putIfAbsent(
                    pack.configured().id(), pack.descriptor().packId());
        }
        List<String> rootPackIds = new ArrayList<>();
        for (PackIdentifier root : roots) {
            String packId = packIdByConfigured.get(root);
            if (packId == null) {
                throw new IllegalArgumentException("no available pack is configured as " + root.value());
            }
            rootPackIds.add(packId);
        }
        Set<String> closure = PackGraph.compositionClosure(
                rootPackIds,
                packId -> Optional.ofNullable(firstByPackId.get(packId)).map(PackUnderResolution::descriptor));
        Composition composition = compose(
                available.stream()
                        .filter(pack -> closure.contains(pack.descriptor().packId()))
                        .toList(),
                policyOf);
        return new Rooted(composition.order(), composition.faults());
    }

    /**
     * One reference as the compose resolves it: the reference an artifact writes, and the pack that holds what it
     * names. The offering read builds these from the references of every pack's graphs and checks them with
     * {@link #referenceFaults} when the compose resolves; the artifact reads build them for one reference at a time.
     * Both build them through {@link #resolveReference}, the one owner of which pack a reference means.
     *
     * @param reference the reference as the artifact writes it
     * @param holdingPackId the {@code pack_id} of the pack that holds what the reference names: the named pack for a
     *     qualified reference, the referring pack or the first other pack holding it for a bare one; empty when the
     *     compose holds no such pack
     */
    public record ResolvedReference(PackQualifiedReference reference, Optional<String> holdingPackId) {

        /**
         * Checks the fields.
         *
         * @param reference the reference as written
         * @param holdingPackId the pack that holds what it names, when there is one
         */
        public ResolvedReference {
            Objects.requireNonNull(reference, "reference");
            Objects.requireNonNull(holdingPackId, "holdingPackId");
        }
    }

    /**
     * The pack of the compose that holds what a reference names, as an artifact writes it: the one owner of "which
     * pack does this reference mean" (FR-013, FR-014, FR-015). A qualified reference is held by the pack of that
     * name. A bare one is held by the referring pack when it holds the artifact, which shadows a same-named artifact
     * of another pack (FR-014), else by the first other pack of the compose that holds it. It judges nothing: whether
     * the holder is a legal one is {@link #referenceFaults}.
     *
     * @param packs the resolved compose
     * @param referring the configured identity of the pack whose artifact writes the reference
     * @param reference the reference as written
     * @return the holding pack; empty when the compose holds no pack of the qualifier's name, or when no pack holds
     *     what a bare reference names
     */
    public static Optional<PackUnderResolution> holderOf(
            List<PackUnderResolution> packs, PackIdentifier referring, PackQualifiedReference reference) {
        Objects.requireNonNull(packs, "packs");
        Objects.requireNonNull(referring, "referring");
        Objects.requireNonNull(reference, "reference");
        if (reference.qualified()) {
            String name = reference.packName().orElseThrow();
            return packs.stream()
                    .filter(pack -> pack.descriptor().name().equals(name))
                    .findFirst();
        }
        Optional<PackUnderResolution> own = packs.stream()
                .filter(pack -> pack.configured().id().equals(referring))
                .findFirst();
        if (own.isPresent() && own.get().holds(reference.urn())) {
            return own;
        }
        return packs.stream()
                .filter(pack -> !pack.configured().id().equals(referring))
                .filter(pack -> pack.holds(reference.urn()))
                .findFirst();
    }

    /**
     * One reference with the pack that holds what it names ({@link #holderOf}), ready for {@link #referenceFaults}.
     *
     * @param packs the resolved compose
     * @param referring the configured identity of the pack whose artifact writes the reference
     * @param reference the reference as written
     * @return the reference and its holding pack's {@code pack_id}, when there is one
     */
    public static ResolvedReference resolveReference(
            List<PackUnderResolution> packs, PackIdentifier referring, PackQualifiedReference reference) {
        return new ResolvedReference(
                reference,
                holderOf(packs, referring, reference)
                        .map(holder -> holder.descriptor().packId()));
    }

    /**
     * Checks one pack's references: a pack-qualified reference must name the referring pack or a pack of the referring
     * pack's own {@code depends_on} closure (FR-017), and a bare reference must resolve in the pack whose artifact
     * writes it (FR-014, FR-015), so an accidental cross-pack coupling cannot resolve by load order. Packs are
     * identified by their descriptor {@code pack_id} throughout.
     *
     * @param packs the resolved compose
     * @param referringPackId the {@code pack_id} of the pack whose artifacts write the references
     * @param references the references as the artifact read resolved them, in the artifact's order
     * @return every fault, in the references' order (#556, FR-006): {@link Failure#REFERENCE_UNQUALIFIED} for a bare
     *     reference that resolves only in another pack, {@link Failure#REFERENCE_PACK_MISSING} for a qualified
     *     reference that names a pack outside the referring pack's closure, and {@link Failure#REFERENCE_ARTIFACT_MISSING}
     *     for one that names a pack of the closure that does not hold the artifact; empty when every reference holds
     * @throws IllegalArgumentException when no pack of the compose has the referring {@code pack_id}
     */
    public static List<Refusal> referenceFaults(
            List<PackUnderResolution> packs, String referringPackId, List<ResolvedReference> references) {
        Objects.requireNonNull(packs, "packs");
        Objects.requireNonNull(referringPackId, "referringPackId");
        Objects.requireNonNull(references, "references");
        Map<String, PackUnderResolution> byId = indexById(packs);
        Map<String, PackUnderResolution> byName = new HashMap<>();
        for (PackUnderResolution pack : packs) {
            byName.putIfAbsent(pack.descriptor().name(), pack);
        }
        Set<String> closure = PackGraph.dependsOnClosure(referringPackId, descriptorLookup(byId));
        PackUnderResolution referring = byId.get(referringPackId);
        if (referring == null) {
            throw new IllegalArgumentException("the referring pack " + referringPackId + " is no pack of the compose");
        }
        String referringLabel = label(referring);
        List<Refusal> faults = new ArrayList<>();
        for (ResolvedReference resolved : references) {
            PackQualifiedReference reference = resolved.reference();
            if (reference.qualified()) {
                qualifiedReferenceFault(reference, byName, closure, referring, referringLabel)
                        .ifPresent(faults::add);
            } else if (resolved.holdingPackId()
                    .filter(id -> !id.equals(referringPackId))
                    .isPresent()) {
                String holdingId = resolved.holdingPackId().orElseThrow();
                PackUnderResolution holding = byId.get(holdingId);
                List<RefusalPack> holder = holding == null ? List.of() : named(holding);
                String holdingLabel = holding == null ? "pack `" + holdingId + "`" : label(holding);
                faults.add(new Refusal(
                        Failure.REFERENCE_UNQUALIFIED,
                        concat(named(referring), holder),
                        referringLabel + " writes the bare reference `" + reference + "`, which resolves only in "
                                + holdingLabel + "; a cross-pack reference is written pack-qualified"));
            }
        }
        return List.copyOf(faults);
    }

    /**
     * One pack's references within a closure, every fault kept (#632 item 3, ruling R-s): each reference its facts list
     * as written, resolved in the closure ({@link #resolveReference}) and checked by {@link #referenceFaults}, each fault
     * as {@link Refusal#toFault()} gives it. It is the one body of the reference check, through
     * {@code PackRulesets.references}: the offering's phase runs it for every member of the closure it composes, and
     * pack-doctor's {@code --full} for every member of each root's composed closure (ruling R-ae).
     *
     * @param closure the closure the pack is judged in, the pack among it
     * @param pack the pack whose references are judged
     * @param facts the pack's composition facts
     * @return every fault, in the references' order; empty when every reference holds
     * @throws IllegalArgumentException when the pack is not of the closure
     */
    public static List<ClosureFault> referenceFaultsOf(
            List<PackUnderResolution> closure, PackUnderResolution pack, PackCompositionFacts facts) {
        Objects.requireNonNull(closure, "closure");
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(facts, "facts");
        return referenceFaults(
                        closure,
                        pack.descriptor().packId(),
                        facts.references().stream()
                                .map(written -> resolveReference(
                                        closure, pack.configured().id(), PackQualifiedReference.parse(written)))
                                .toList())
                .stream()
                .map(Refusal::toFault)
                .toList();
    }

    /**
     * One pack's substep delegation faults within a closure, every fault kept (#632 item 3, ruling R-s): the candidates
     * its facts list, judged by {@link #unresolvedDelegations}. It is the one body of the delegation check, through
     * {@code PackRulesets.references}: the offering's phase runs it for every member of the closure it composes, and
     * pack-doctor's {@code --full} for every member of each root's composed closure (ruling R-ae).
     *
     * @param closure the closure the pack is judged in, the pack among it
     * @param pack the pack whose candidates are judged
     * @param facts the pack's composition facts
     * @return every fault, in the candidates' order; empty when every candidate resolves
     */
    public static List<ClosureFault> delegationFaultsOf(
            List<PackUnderResolution> closure, PackUnderResolution pack, PackCompositionFacts facts) {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(facts, "facts");
        return unresolvedDelegations(closure, pack.descriptor().packId(), facts.delegations());
    }

    /**
     * Every substep delegation candidate a pack writes with another pack's name when that pack is of the compose and of
     * the writer's {@code depends_on} closure and does not hold an artifact of the candidate's kind and id (FR-005).
     * It runs before {@link #referenceFaults}, so such a candidate is refused once, by its own code, and not again as the
     * reference of its {@code scope} edge. A candidate whose pack the compose does not hold, or holds outside the
     * closure, is left to the reference check of its edge ({@code pack_reference_pack_missing}).
     *
     * @param packs the resolved compose
     * @param referringPackId the {@code pack_id} of the pack whose mission types write the candidates
     * @param candidates the candidates, as {@link SubstepDelegationRule#qualifiedCandidates} lists them
     * @return one fault per such candidate, in order (#556, FR-006): {@link RefusalCode#PACK_UNREADABLE}, naming both
     *     packs, with one violation {@value SubstepDelegationRule#UNRESOLVED} at the mission type file
     */
    public static List<ClosureFault> unresolvedDelegations(
            List<PackUnderResolution> packs,
            String referringPackId,
            List<SubstepDelegationRule.QualifiedCandidate> candidates) {
        Objects.requireNonNull(packs, "packs");
        Objects.requireNonNull(referringPackId, "referringPackId");
        Objects.requireNonNull(candidates, "candidates");
        if (candidates.isEmpty()) {
            return List.of();
        }
        List<ClosureFault> faults = new ArrayList<>();
        Map<String, PackUnderResolution> byId = indexById(packs);
        Map<String, PackUnderResolution> byName = new HashMap<>();
        packs.forEach(pack -> byName.putIfAbsent(pack.descriptor().name(), pack));
        Set<String> closure = PackGraph.dependsOnClosure(referringPackId, descriptorLookup(byId));
        PackUnderResolution referring = byId.get(referringPackId);
        for (SubstepDelegationRule.QualifiedCandidate candidate : candidates) {
            PackUnderResolution target =
                    byName.get(candidate.reference().packName().orElseThrow());
            if (target == null
                    || !closure.contains(target.descriptor().packId())
                    || target.holds(candidate.reference().urn())) {
                continue;
            }
            String reason = candidate.unresolved(label(target));
            List<RefusalPack> named = referring == null ? named(target) : named(referring, target);
            faults.add(ClosureFault.of(
                    candidate
                            .reference()
                            .asUrn()
                            .map(urn -> PackOrigins.of(named.getFirst().packId(), urn))
                            .orElseGet(() -> PackOrigins.firstOf(named)),
                    RefusalCode.PACK_UNREADABLE,
                    (referring == null ? "pack `" + referringPackId + "`" : label(referring)) + ": " + reason,
                    named,
                    List.of(new RefusalViolation(candidate.file(), SubstepDelegationRule.UNRESOLVED, reason)),
                    List.of()));
        }
        return List.copyOf(faults);
    }

    /**
     * The fault of a pack-qualified reference whose pack the compose does not hold, whose pack lies outside the
     * referring pack's {@code depends_on} closure, or whose pack does not hold the graph-authored artifact, or the term,
     * it names.
     */
    private static Optional<Refusal> qualifiedReferenceFault(
            PackQualifiedReference reference,
            Map<String, PackUnderResolution> byName,
            Set<String> closure,
            PackUnderResolution referring,
            String referringLabel) {
        String missing = reference.packName().orElseThrow();
        PackUnderResolution target = byName.get(missing);
        if (target == null) {
            return Optional.of(new Refusal(
                    Failure.REFERENCE_PACK_MISSING,
                    named(referring),
                    referringLabel + " writes the reference `" + reference + "`, but the compose holds no pack"
                            + " named `" + missing + "`"));
        }
        if (!closure.contains(target.descriptor().packId())) {
            return Optional.of(new Refusal(
                    Failure.REFERENCE_PACK_MISSING,
                    named(referring, target),
                    referringLabel + " writes the reference `" + reference + "`, but " + label(target)
                            + " is outside its depends_on closure"));
        }
        Optional<Urn> urn = reference.asUrn();
        if (urn.isPresent()
                && urn.get().kind().edgeTarget()
                && (urn.get().kind().artifactKind().isPresent() || urn.get().kind() == NodeKind.TERM)
                && !target.holds(urn.get().toString())) {
            return Optional.of(new Refusal(
                    Failure.REFERENCE_ARTIFACT_MISSING,
                    named(referring, target),
                    referringLabel + " writes the reference `" + reference + "`, but " + label(target)
                            + " does not hold `" + urn.get() + "`"));
        }
        return Optional.empty();
    }

    /** The descriptor of a {@code pack_id} of the compose, the first holder's, for {@link PackGraph}'s walks. */
    static Function<String, Optional<PackDescriptor>> descriptorLookup(Map<String, PackUnderResolution> byId) {
        return packId -> Optional.ofNullable(byId.get(packId)).map(PackUnderResolution::descriptor);
    }

    /**
     * Every two packs that ask one pack for ranges no version can satisfy together (ADR-0053 decision 7; the operator
     * ruling of 2026-11-03): the compose holds one copy of the depended-on pack, so two declarations whose ranges
     * share no version, including ranges that only touch ({@code <2} and {@code >=2}), cannot both be honoured. Each
     * refusal names both declaring packs and both ranges, and they come before the held version is checked against
     * either range. A range pair that overlaps, even only partly, is fine and is not reported. A dependency on an
     * unknown pack is left to {@link #dependenciesOf}, which refuses it with its own reason.
     */
    private static List<Refusal> disjointRanges(
            List<PackUnderResolution> ordered, Map<String, PackUnderResolution> byId) {
        List<Refusal> faults = new ArrayList<>();
        Map<String, List<Declared>> byTarget = new LinkedHashMap<>();
        for (PackUnderResolution pack : ordered) {
            for (PackDependency dependency : pack.descriptor().dependencies()) {
                if (byId.containsKey(dependency.packId())) {
                    byTarget.computeIfAbsent(dependency.packId(), key -> new ArrayList<>())
                            .add(new Declared(pack, dependency.range()));
                }
            }
        }
        for (Map.Entry<String, List<Declared>> asked : byTarget.entrySet()) {
            List<Declared> declarations = asked.getValue();
            for (int later = 1; later < declarations.size(); later++) {
                for (int earlier = 0; earlier < later; earlier++) {
                    Declared first = declarations.get(earlier);
                    Declared second = declarations.get(later);
                    if (!Pep440Range.overlaps(first.range(), second.range())) {
                        faults.add(new Refusal(
                                Failure.OUT_OF_RANGE,
                                named(second.pack(), first.pack()),
                                "packs `" + first.pack().descriptor().name() + "` ("
                                        + first.pack().descriptor().packId() + ") and `"
                                        + second.pack().descriptor().name() + "` ("
                                        + second.pack().descriptor().packId() + ") require pack `"
                                        + nameOf(asked.getKey(), byId) + "` (" + asked.getKey() + ") in ranges `"
                                        + first.range() + "` and `" + second.range()
                                        + "`, which no version satisfies together"));
                    }
                }
            }
        }
        return faults;
    }

    private record Declared(PackUnderResolution pack, String range) {}

    /**
     * The maximal members of a set of a compose's packs: those no other member builds on, over {@code depends_on} and
     * {@code parent_pack} transitively within the compose (ruling A), in the set's order. It is the one order the
     * per-id rules and the settlement read, for a caller outside the domain.
     *
     * @param compose the packs of the compose; the first holder of a {@code pack_id} stands for it
     * @param packs the set, packs of the compose
     * @return its maximal members
     */
    public static List<PackUnderResolution> maximal(
            List<PackUnderResolution> compose, Collection<PackUnderResolution> packs) {
        Objects.requireNonNull(compose, "compose");
        Objects.requireNonNull(packs, "packs");
        return BuildsOn.of(compose).maximal(packs);
    }

    /**
     * Which packs of a compose each pack builds on, over {@code depends_on} and {@code parent_pack} transitively,
     * within the compose (ruling A, {@link PackGraph#buildsOn}): the one order the per-id rules, the settlement and the
     * layer merge read. It is strict over an acyclic closure, which is the only closure the per-id rules run over.
     */
    static final class BuildsOn {

        private final Map<String, Set<String>> ancestors;

        private BuildsOn(Map<String, Set<String>> ancestors) {
            this.ancestors = ancestors;
        }

        /**
         * The order over a compose.
         *
         * @param compose the packs of the compose; the first holder of a {@code pack_id} stands for it
         * @return the order
         */
        static BuildsOn of(List<PackUnderResolution> compose) {
            Map<String, PackUnderResolution> byId = new LinkedHashMap<>();
            compose.forEach(pack -> byId.putIfAbsent(pack.descriptor().packId(), pack));
            Map<String, Set<String>> ancestors = new HashMap<>();
            byId.forEach((packId, pack) -> {
                Set<String> reached = new HashSet<>(PackGraph.ancestorsOf(
                        PackGraph.buildsOn(pack.descriptor()),
                        byId,
                        member -> PackGraph.buildsOn(member.descriptor())));
                reached.retainAll(byId.keySet());
                reached.remove(packId);
                ancestors.put(packId, Set.copyOf(reached));
            });
            return new BuildsOn(ancestors);
        }

        /**
         * Whether one pack builds on another.
         *
         * @param dependent the pack that may build on the other
         * @param dependency the other pack
         * @return {@code true} when {@code dependent} reaches {@code dependency} over its builds-on edges
         */
        boolean on(PackUnderResolution dependent, PackUnderResolution dependency) {
            return ancestors
                    .getOrDefault(dependent.descriptor().packId(), Set.of())
                    .contains(dependency.descriptor().packId());
        }

        /**
         * The maximal members of a set: those no other member builds on, in the set's order.
         *
         * @param packs the set
         * @return its maximal members
         */
        List<PackUnderResolution> maximal(Collection<PackUnderResolution> packs) {
            return packs.stream()
                    .filter(pack -> packs.stream().noneMatch(other -> on(other, pack)))
                    .toList();
        }

        /**
         * The members of a set one member replaces directly: those it builds on with no member between (DC-8 (a)).
         *
         * @param holder the member
         * @param packs the set
         * @return the members directly below it, in the set's order
         */
        List<PackUnderResolution> directlyBelow(PackUnderResolution holder, Collection<PackUnderResolution> packs) {
            return packs.stream()
                    .filter(below -> on(holder, below))
                    .filter(below -> packs.stream().noneMatch(between -> on(holder, between) && on(between, below)))
                    .toList();
        }
    }

    /** What a contest is of: the packs that hold one artifact, or the packs that change it (DC-15). */
    private enum Contest {
        /** Holders of the artifact. */
        DEFINE("hold"),
        /** Packs whose artifacts carry an {@code overrides} edge to it. */
        CHANGE("change");

        private final String verb;

        Contest(String verb) {
            this.verb = verb;
        }
    }

    /**
     * The per-id rules of an acyclic closure (ADR-0095; design section 3): the {@code overrides} entries that cannot
     * stand, every contest of the packs that change one artifact, then per held artifact every bare redefinition and
     * every contest of its holders. Artifacts are compared by their bare URN: a {@code <pack>::} qualifier on a
     * reference or an {@code overrides.artifact} names where it is read, not which artifact it is.
     */
    private static List<Refusal> perIdFaults(List<PackUnderResolution> ordered, Supplier<PerPackPolicy> policy) {
        BuildsOn order = BuildsOn.of(ordered);
        Map<String, List<PackUnderResolution>> holders =
                byArtifact(ordered, PackCompositionResolver::contestableDefinitions);
        List<Refusal> faults = new ArrayList<>(entryFaults(ordered, order, holders));
        faults.addAll(contests(
                ordered, order, byArtifact(ordered, PackUnderResolution::changedArtifacts), Contest.CHANGE, policy));
        faults.addAll(contests(ordered, order, holders, Contest.DEFINE, policy));
        faults.addAll(stepsWithoutTheirMissionType(ordered, order, holders));
        return faults;
    }

    /**
     * Every step a pack holds without holding its mission type where no holder of the mission type builds on the pack
     * (design section 3, Steps): such a copy would be a step of no mission type in force, so it would silently never
     * be in force. A pack that builds on a holder of {@code M} and holds {@code action:M/s} but not {@code M} redefines
     * {@code M} without a replacement entry, which is a bare redefinition: the remedy is to hold {@code M} and replace
     * it. A pack related to no holder of {@code M} holds a step of a mission type it does not build on. A step held by
     * a pack that a holder of {@code M} builds on is a step of that holder's {@code M} (A7, DIV-243), and a step whose
     * mission type no pack holds is placed by its holders, so neither is refused here. Each such step is one refusal:
     * it names the pack, then each holder of {@code M} it directly builds on, or, when it builds on none, the maximal
     * holders of {@code M}.
     */
    private static List<Refusal> stepsWithoutTheirMissionType(
            List<PackUnderResolution> ordered, BuildsOn order, Map<String, List<PackUnderResolution>> holders) {
        List<Refusal> faults = new ArrayList<>();
        for (PackUnderResolution pack : ordered) {
            Set<String> steps = new LinkedHashSet<>();
            pack.referableArtifacts().forEach(held -> steps.add(bare(held)));
            for (String step : steps) {
                Optional<Urn> type = Urn.parse(step).flatMap(StepHolding::missionTypeOf);
                if (type.isEmpty()) {
                    continue;
                }
                String missionType = type.get().toString();
                List<PackUnderResolution> typeHolders = holders.getOrDefault(missionType, List.of());
                if (typeHolders.isEmpty()
                        || typeHolders.contains(pack)
                        || typeHolders.stream().anyMatch(holder -> order.on(holder, pack))) {
                    continue;
                }
                String holdsTheStep = label(pack) + " holds the step `" + step + "` but not its mission type `"
                        + missionType + "`; a step is part of its mission type, so ";
                List<PackUnderResolution> builtOn = order.maximal(typeHolders.stream()
                        .filter(holder -> order.on(pack, holder))
                        .toList());
                faults.add(
                        builtOn.isEmpty()
                                ? stepOfAMissionTypeNotBuiltOn(
                                        pack, missionType, order.maximal(typeHolders), holdsTheStep)
                                : stepRedefiningItsMissionType(pack, missionType, builtOn, holdsTheStep));
            }
        }
        return faults;
    }

    /** The refusal of a step whose holder builds on no holder of its mission type (DC-26). */
    private static Refusal stepOfAMissionTypeNotBuiltOn(
            PackUnderResolution pack, String missionType, List<PackUnderResolution> holders, String holdsTheStep) {
        List<PackUnderResolution> named = new ArrayList<>(List.of(pack));
        named.addAll(holders);
        return new Refusal(
                Failure.SIBLING_CONFLICT,
                named(named.toArray(PackUnderResolution[]::new)),
                holdsTheStep + "its copy would never be in force: " + labels(holders) + " hold `" + missionType
                        + "`, and it builds on no pack that holds it; keep the step in a pack that holds `"
                        + missionType + "`, declare depends_on on one and hold and replace `" + missionType
                        + "` with a replacement entry, or hold `" + missionType + "` too and settle the contest from a"
                        + " pack that builds on every holder of it and holds no copy");
    }

    /**
     * The refusal of a step whose holder builds on holders of its mission type without holding it (DC-26): one
     * refusal, naming the step's holder, then each holder of the mission type it directly builds on.
     */
    private static Refusal stepRedefiningItsMissionType(
            PackUnderResolution pack, String missionType, List<PackUnderResolution> builtOn, String holdsTheStep) {
        List<PackUnderResolution> named = new ArrayList<>(List.of(pack));
        named.addAll(builtOn);
        String entries = builtOn.stream()
                .map(replaced -> "{artifact: " + missionType + ", replaces: "
                        + replaced.descriptor().packId() + ", version: "
                        + replaced.descriptor().packVersion() + "}")
                .collect(Collectors.joining(" and "));
        String redefined;
        String replace;
        String keep;
        if (builtOn.size() == 1) {
            redefined = label(builtOn.getFirst()) + ", a pack it builds on,";
            replace = "an overrides entry " + entries + " to replace it";
            keep = label(builtOn.getFirst());
        } else {
            redefined = labels(builtOn) + ", packs it builds on,";
            replace = "the overrides entries " + entries + " to replace them";
            keep = "a pack that holds `" + missionType + "`";
        }
        return new Refusal(
                Failure.SIBLING_CONFLICT,
                named(named.toArray(PackUnderResolution[]::new)),
                holdsTheStep + "it redefines `" + missionType + "` of " + redefined
                        + " without a replacement entry, and its copy would never be in force; hold `" + missionType
                        + "` and declare " + replace + ", or keep the step in " + keep);
    }

    /**
     * What a pack defines that its holders can contest or replace: everything but a mission type's steps. A step
     * {@code action:<M>/<step>} is part of its mission type {@code M}, so the entries on {@code M} cover it and it adds
     * no contest or replacement of its own; the layer merge places it by {@code M} (design section 3, Steps). A step
     * is what {@link StepHolding#missionTypeOf} names a mission type of, the one predicate the merge and the steps
     * rule read too.
     */
    private static List<String> contestableDefinitions(PackUnderResolution pack) {
        return pack.referableArtifacts().stream()
                .filter(urn ->
                        Urn.parse(bare(urn)).flatMap(StepHolding::missionTypeOf).isEmpty())
                .toList();
    }

    /** Each artifact, by bare URN, with the packs that hold or change it, in the given order, each pack once. */
    private static Map<String, List<PackUnderResolution>> byArtifact(
            List<PackUnderResolution> ordered, Function<PackUnderResolution, List<String>> artifactsOf) {
        Map<String, List<PackUnderResolution>> packs = new LinkedHashMap<>();
        for (PackUnderResolution pack : ordered) {
            for (String artifact : artifactsOf.apply(pack)) {
                List<PackUnderResolution> held = packs.computeIfAbsent(bare(artifact), key -> new ArrayList<>());
                if (!held.contains(pack)) {
                    held.add(pack);
                }
            }
        }
        return packs;
    }

    /**
     * Every {@code overrides} entry that cannot stand whatever another pack does (design section 3 step 2, DC-16),
     * pack by pack in the given order and entry by entry in file order: a replacement whose pack holds no copy of the
     * artifact, or that names a pack it does not build on or one that holds no copy; a settlement declared by a holder
     * of the artifact. Preset replacements are judged with the presets ({@link #presetContests}).
     */
    private static List<Refusal> entryFaults(
            List<PackUnderResolution> ordered, BuildsOn order, Map<String, List<PackUnderResolution>> holders) {
        Map<String, PackUnderResolution> byId = firstById(ordered);
        List<Refusal> faults = new ArrayList<>();
        for (PackUnderResolution declarer : ordered) {
            for (PackOverride entry : declarer.descriptor().overrides()) {
                switch (entry) {
                    case PackOverride.Replacement replacement ->
                        replacementFault(declarer, replacement, order, byId, holders)
                                .ifPresent(faults::add);
                    case PackOverride.Settlement settlement -> {
                        String artifact = bare(settlement.artifact());
                        List<PackUnderResolution> held = holders.getOrDefault(artifact, List.of());
                        if (held.contains(declarer)) {
                            List<PackUnderResolution> named = new ArrayList<>(List.of(declarer));
                            order.maximal(held).stream()
                                    .filter(pack -> !pack.equals(declarer))
                                    .forEach(named::add);
                            faults.add(new Refusal(
                                    Failure.SIBLING_CONFLICT,
                                    named(named.toArray(PackUnderResolution[]::new)),
                                    label(declarer) + " settles the artifact `" + artifact + "` for pack `"
                                            + settlement.member() + "`, but it holds a copy of it: a holder replaces"
                                            + " a copy it builds on with a replacement entry, and does not settle"));
                        }
                    }
                    case PackOverride.PresetReplacement preset -> {
                        // judged with the presets, whose ids a PackUnderResolution does not carry
                    }
                }
            }
        }
        return faults;
    }

    /** The fault of one replacement entry that cannot stand, if any (design section 3 step 2, DC-16). */
    private static Optional<Refusal> replacementFault(
            PackUnderResolution declarer,
            PackOverride.Replacement replacement,
            BuildsOn order,
            Map<String, PackUnderResolution> byId,
            Map<String, List<PackUnderResolution>> holders) {
        String artifact = bare(replacement.artifact());
        List<PackUnderResolution> held = holders.getOrDefault(artifact, List.of());
        PackUnderResolution replaced = byId.get(replacement.replaces());
        List<RefusalPack> named = replaced == null ? named(declarer) : named(declarer, replaced);
        String replacedLabel = replaced == null ? "pack `" + replacement.replaces() + "`" : label(replaced);
        String declares = label(declarer) + " declares that its copy of `" + artifact + "` replaces the copy of "
                + replacedLabel + ", but ";
        Optional<Urn> missionType = Urn.parse(artifact).flatMap(StepHolding::missionTypeOf);
        if (missionType.isPresent()) {
            // A step is part of its mission type: the entry on the mission type covers it (design section 3, Steps).
            return Optional.of(new Refusal(
                    Failure.SIBLING_CONFLICT,
                    named,
                    declares + "a step has no replacement entry of its own; the entry on its mission type `"
                            + missionType.get() + "` covers it"));
        }
        if (!held.contains(declarer)) {
            return Optional.of(
                    new Refusal(Failure.SIBLING_CONFLICT, named, declares + "it holds no copy of the artifact"));
        }
        if (replaced == null || !order.on(declarer, replaced)) {
            return Optional.of(new Refusal(
                    Failure.SIBLING_CONFLICT,
                    named,
                    declares + "it does not build on that pack; a pack replaces only a copy of a pack it depends on"
                            + " over depends_on or parent_pack"));
        }
        if (!held.contains(replaced)) {
            return Optional.of(
                    new Refusal(Failure.SIBLING_CONFLICT, named, declares + "that pack holds no copy of the artifact"));
        }
        return Optional.empty();
    }

    /**
     * Every contest and, for holders, every bare redefinition, artifact by artifact (design section 3 steps 1 and 3 to
     * 6). A holder must name each copy it directly replaces with a replacement entry (a1, DC-8 (a)); two or more
     * maximal holders, or changers, contest the artifact unless {@link #settle} settles it. Two ordered changers do not
     * contest (DC-15), and a definer and an enhancer, or two enhancers, contest nothing (A14, rule C14).
     */
    private static List<Refusal> contests(
            List<PackUnderResolution> ordered,
            BuildsOn order,
            Map<String, List<PackUnderResolution>> packsByArtifact,
            Contest contest,
            Supplier<PerPackPolicy> policy) {
        List<Refusal> faults = new ArrayList<>();
        for (Map.Entry<String, List<PackUnderResolution>> held : packsByArtifact.entrySet()) {
            String artifact = held.getKey();
            List<PackUnderResolution> packs = held.getValue();
            if (contest == Contest.DEFINE) {
                faults.addAll(bareRedefinitions(artifact, packs, order));
            }
            List<PackUnderResolution> contestants = order.maximal(packs);
            if (contestants.size() < 2) {
                continue;
            }
            if (settle(ordered, artifact, contestants, policy) instanceof Settlement.Unsettled unsettled) {
                faults.add(new Refusal(
                        Failure.SIBLING_CONFLICT,
                        named(unsettled.named().toArray(PackUnderResolution[]::new)),
                        labels(contestants) + (contestants.size() == 2 ? " both " : " all ") + contest.verb
                                + " the artifact `" + artifact + "`, and none builds on the others; "
                                + unsettled.reason()));
            }
        }
        return faults;
    }

    /**
     * Every holder that redefines a copy it directly replaces without a replacement entry naming it (a1, DC-8 (a)):
     * the redefining holder, then the replaced one.
     */
    private static List<Refusal> bareRedefinitions(String artifact, List<PackUnderResolution> holders, BuildsOn order) {
        List<Refusal> faults = new ArrayList<>();
        for (PackUnderResolution holder : holders) {
            for (PackUnderResolution replaced : order.directlyBelow(holder, holders)) {
                boolean declared = holder.descriptor().overrides().stream()
                        .filter(PackOverride.Replacement.class::isInstance)
                        .map(PackOverride.Replacement.class::cast)
                        .anyMatch(entry -> bare(entry.artifact()).equals(artifact)
                                && entry.replaces().equals(replaced.descriptor().packId()));
                if (!declared) {
                    faults.add(new Refusal(
                            Failure.SIBLING_CONFLICT,
                            named(holder, replaced),
                            label(holder) + " redefines the artifact `" + artifact + "` of " + label(replaced)
                                    + ", a pack it builds on, without a replacement entry; declare an overrides"
                                    + " entry {artifact: " + artifact + ", replaces: "
                                    + replaced.descriptor().packId() + ", version: "
                                    + replaced.descriptor().packVersion() + "} to replace it"));
                }
            }
        }
        return faults;
    }

    /**
     * How a contest is settled (ruling A, a5 as refined by DC-6; design section 3 step 5): by the member the maximal
     * counting settlers name, or not at all. The compose and the layer merge both ask here, so they agree on every
     * contest.
     */
    public sealed interface Settlement {

        /**
         * The contest is settled.
         *
         * @param winner the contestant whose copy is in force
         * @param settlers the maximal counting settlers that decided it, each naming the winner
         */
        record Settled(PackUnderResolution winner, List<PackUnderResolution> settlers) implements Settlement {

            /**
             * Copies the list.
             *
             * @param winner the winning contestant
             * @param settlers the deciding settlers
             */
            public Settled {
                Objects.requireNonNull(winner, "winner");
                settlers = List.copyOf(settlers);
            }
        }

        /**
         * The contest is not settled: no settlement counts, two or more maximal counting settlers name different
         * contestants, or the one maximal counting settler names two or more, so it disagrees with itself (DC-27). The
         * reason says which.
         *
         * @param reason the clause a refusal ends with
         * @param named the packs a refusal names: the disagreeing settlers first, then the contestants, the second in
         *     the stable order first
         */
        record Unsettled(String reason, List<PackUnderResolution> named) implements Settlement {

            /**
             * Copies the list.
             *
             * @param reason the clause
             * @param named the packs named
             */
            public Unsettled {
                Objects.requireNonNull(reason, "reason");
                named = List.copyOf(named);
            }
        }
    }

    /** A settlement entry that does not count, and why, as an unsettled contest names it (DC-13). */
    private record NotCounting(PackUnderResolution declarer, String member, String why) {}

    /**
     * Settles a contest (ruling A, answer 5 as refined by DC-6, DC-13 and DC-18; design section 3 step 5). A settlement
     * entry on the artifact counts when it names a contestant and its pack builds on every contestant and holds no
     * copy; any other entry is ignored, and named only when the contest stays unsettled. Of the counting settlers, the
     * maximal ones (those no other settler builds on) decide: when they all name one member, it wins; otherwise the
     * contest is unsettled until a pack that builds on all of them settles it. One settler's own counting entries
     * that name different members disagree as two settlers would (DC-6), so neither its file order nor any other
     * order picks one. The authored-against version is each
     * settler's provenance and need not match (DC-18). No order breaks a tie.
     *
     * @param compose the packs of the compose, each {@code pack_id} once
     * @param artifact the bare URN of the contested artifact, or for a step the mission type whose contest it shares
     * @param contestants the contestants, two or more maximal holders or changers, in any order
     * @return the settlement
     */
    public static Settlement settle(
            List<PackUnderResolution> compose, String artifact, List<PackUnderResolution> contestants) {
        return settle(compose, artifact, contestants, () -> new PerPackPolicy(Map.of()));
    }

    private static Settlement settle(
            List<PackUnderResolution> compose,
            String artifact,
            List<PackUnderResolution> contestants,
            Supplier<PerPackPolicy> policy) {
        Objects.requireNonNull(compose, "compose");
        Objects.requireNonNull(artifact, "artifact");
        Objects.requireNonNull(contestants, "contestants");
        BuildsOn order = BuildsOn.of(compose);
        Map<String, PackUnderResolution> members = new LinkedHashMap<>();
        contestants.forEach(pack -> members.put(pack.descriptor().packId(), pack));
        Map<PackUnderResolution, Set<String>> counting = new LinkedHashMap<>();
        List<NotCounting> notCounting = new ArrayList<>();
        List<PackUnderResolution> ordered = new ArrayList<>(compose);
        ordered.sort(STABLE_ORDER);
        for (PackUnderResolution declarer : ordered) {
            for (PackOverride.Settlement entry : declarer.descriptor().settlements()) {
                if (!bare(entry.artifact()).equals(artifact)) {
                    continue;
                }
                if (!members.containsKey(entry.member())) {
                    notCounting.add(new NotCounting(declarer, entry.member(), "names no contestant"));
                } else if (definesArtifact(declarer, artifact)) {
                    notCounting.add(new NotCounting(declarer, entry.member(), "holds a copy itself"));
                } else if (!contestants.stream().allMatch(contestant -> order.on(declarer, contestant))) {
                    notCounting.add(new NotCounting(declarer, entry.member(), "does not build on every contestant"));
                } else {
                    counting.computeIfAbsent(declarer, ignored -> new LinkedHashSet<>())
                            .add(entry.member());
                }
            }
        }
        List<PackUnderResolution> named = contestantsNamed(contestants);
        if (counting.isEmpty()) {
            return new Settlement.Unsettled(
                    noSettlement(notCounting, unsettleable(compose, order, artifact, contestants, policy)), named);
        }
        List<PackUnderResolution> deciding = order.maximal(counting.keySet());
        Set<String> chosen = new LinkedHashSet<>();
        deciding.forEach(settler -> chosen.addAll(Objects.requireNonNull(counting.get(settler), "its members")));
        if (chosen.size() == 1) {
            return new Settlement.Settled(
                    Objects.requireNonNull(members.get(chosen.iterator().next()), "a member"), deciding);
        }
        List<PackUnderResolution> declarersFirst = new ArrayList<>(deciding);
        named.stream().filter(pack -> !declarersFirst.contains(pack)).forEach(declarersFirst::add);
        if (deciding.size() == 1) {
            // One maximal settler whose entries name two or more contestants disagrees with itself (DC-6): no file
            // order picks one of its entries.
            PackUnderResolution settler = deciding.getFirst();
            return new Settlement.Unsettled(
                    disagreesWithItself(settler, Objects.requireNonNull(counting.get(settler), "its members"))
                            + notCountingClauses(notCounting),
                    declarersFirst);
        }
        return new Settlement.Unsettled(
                settlersUnordered(deciding, counting) + notCountingClauses(notCounting), declarersFirst);
    }

    /**
     * The clause of a contest whose maximal settlers name different contestants. A maximal settler that disagrees with
     * itself among several (DC-27) is named as such, so the remedy of keeping one of its entries is not missed.
     */
    private static String settlersUnordered(
            List<PackUnderResolution> deciding, Map<PackUnderResolution, Set<String>> counting) {
        StringBuilder reason = new StringBuilder("the settlements of " + labels(deciding)
                + ", none of which builds on the others, name different" + " contestants");
        for (PackUnderResolution settler : deciding) {
            Set<String> itsMembers = Objects.requireNonNull(counting.get(settler), "its members");
            if (itsMembers.size() > 1) {
                reason.append("; the settlements of ")
                        .append(label(settler))
                        .append(" alone name different contestants (")
                        .append(itsMembers.stream()
                                .sorted()
                                .map(member -> "`" + member + "`")
                                .collect(Collectors.joining(" and ")))
                        .append(")");
            }
        }
        return reason.append(", so the contest stays unsettled until a pack that builds on all of them settles it")
                .toString();
    }

    /** The clause of a contest whose one maximal settler names two or more of its contestants (DC-6). */
    private static String disagreesWithItself(PackUnderResolution settler, Set<String> members) {
        return "the settlements of " + label(settler) + " name different contestants ("
                + members.stream().sorted().map(member -> "`" + member + "`").collect(Collectors.joining(" and "))
                + "), so the contest stays unsettled; keep one settlement of the artifact in that pack, or settle it"
                + " from a pack that builds on it";
    }

    /** Whether a pack holds a copy of an artifact, by bare URN, steps included. */
    private static boolean definesArtifact(PackUnderResolution pack, String artifact) {
        return pack.referableArtifacts().stream().anyMatch(held -> bare(held).equals(artifact));
    }

    /** The contestants as a refusal names them: in the stable order, the second first, whatever order they came in. */
    private static List<PackUnderResolution> contestantsNamed(List<PackUnderResolution> contestants) {
        List<PackUnderResolution> named = new ArrayList<>(contestants);
        named.sort(STABLE_ORDER);
        named.addFirst(named.remove(1));
        return named;
    }

    /**
     * The remedy of a contest no settlement counts for, naming each entry that did not count and why (DC-13). When no
     * settlement could pass integrity either (DC-5), it says so instead of pointing at a settlement: whichever
     * contestant a settlement named, the artifact would stay above {@code open} along the closure without it and the
     * settlers that decided it.
     */
    private static String noSettlement(List<NotCounting> notCounting, Optional<PerPackPolicy.Level> unsettleable) {
        String remedy = unsettleable
                .map(level -> "no settlement counts for it, and none can pass integrity: the artifact is "
                        + level.level().token() + " along the closure"
                        + level.setBy()
                                .map(set -> " (set by pack " + set.value() + ")")
                                .orElse("")
                        + " and stays above open without any one contestant and the settlers that could settle for it"
                        + " together, so no settlement can displace the other"
                        + " copies. Keep only one holder in the activation's closure, or ask the author of the pack"
                        + " that sets the level to open it")
                .orElse("no settlement counts for it; declare depends_on between them, or settle the contest from a"
                        + " pack that builds on all of them and holds no copy");
        return remedy + notCountingClauses(notCounting);
    }

    /** The clauses naming each settlement entry of the contest that does not count, and why (DC-13). */
    private static String notCountingClauses(List<NotCounting> notCounting) {
        StringBuilder clauses = new StringBuilder();
        for (NotCounting entry : notCounting) {
            clauses.append("; the settlement naming `")
                    .append(entry.member())
                    .append("` by ")
                    .append(label(entry.declarer()))
                    .append(" does not count, because it ")
                    .append(entry.why());
        }
        return clauses.toString();
    }

    /**
     * Whether no settlement of a contest could pass integrity (DC-5; design section 3 "Integrity"). A settlement for a
     * member displaces every other contestant's copy, judged along the closure without the member and the maximal
     * counting settlers, and a level along a closure is the highest any of its packs sets, so the settlement passes
     * only when every pack that sets a level above {@code open} on the artifact is the member or one of those
     * settlers. Only a pack that builds on every contestant and holds no copy can settle, and maximal settlers that
     * name one member together are unordered by builds-on (DC-6), so some settlement for a member can pass exactly when
     * every other pack that sets a level above {@code open} could settle and no two of them build one on the other:
     * they then settle for the member together, alone or with a pack that sets none. No settlement can pass when no
     * contestant admits one. The answer is the level along the whole closure, and the pack that sets it.
     */
    private static Optional<PerPackPolicy.Level> unsettleable(
            List<PackUnderResolution> compose,
            BuildsOn order,
            String artifact,
            List<PackUnderResolution> contestants,
            Supplier<PerPackPolicy> policies) {
        Optional<Urn> urn = Urn.parse(artifact);
        PerPackPolicy policy = policies.get();
        if (urn.isEmpty() || policy.byPack().isEmpty()) {
            return Optional.empty();
        }
        List<PackUlid> closure = compose.stream()
                .map(PackUnderResolution::descriptorId)
                .distinct()
                .toList();
        Set<PackUlid> couldSettle = compose.stream()
                .filter(pack -> !contestants.contains(pack) && !definesArtifact(pack, artifact))
                .filter(pack -> contestants.stream().allMatch(contestant -> order.on(pack, contestant)))
                .map(PackUnderResolution::descriptorId)
                .collect(Collectors.toSet());
        Map<PackUlid, PackUnderResolution> raising = new LinkedHashMap<>();
        compose.stream()
                .filter(pack ->
                        policy.levelIn(List.of(pack.descriptorId()), urn.get()).level() != MutabilityLevel.OPEN)
                .forEach(pack -> raising.putIfAbsent(pack.descriptorId(), pack));
        for (PackUnderResolution member : contestants) {
            List<PackUnderResolution> mustSettle = raising.values().stream()
                    .filter(pack -> !pack.descriptorId().equals(member.descriptorId()))
                    .toList();
            boolean allCouldSettle = mustSettle.stream().allMatch(pack -> couldSettle.contains(pack.descriptorId()));
            if (allCouldSettle && order.maximal(mustSettle).size() == mustSettle.size()) {
                return Optional.empty();
            }
        }
        return Optional.of(policy.levelIn(closure, urn.get()));
    }

    /**
     * Every preset fault of a compose (ruling B with DC-7 and DC-17; design section 6), by preset id in first-held
     * order: a preset replacement entry that cannot stand (its pack holds no copy of the preset, or it names a pack its
     * pack does not build on or one that holds no copy), a holder that builds on another holder of the id without a
     * preset replacement entry naming each copy it directly replaces (the redefining holder, then the replaced one),
     * and two holders of which neither builds on the other (the second first, as an artifact contest names them). No
     * entry settles a preset contest (C-007). The preset ids are composition facts a {@link PackUnderResolution} does
     * not carry, so this is a phase of its own, which the offering runs after the references.
     *
     * @param ordered the packs of one compose, in merge order
     * @param presetIdsOf the ids of the presets a pack holds
     * @return a {@link Failure#SIBLING_CONFLICT} for each fault; empty when there is none
     */
    public static List<Refusal> presetContests(
            List<PackUnderResolution> ordered, Function<PackUnderResolution, Collection<String>> presetIdsOf) {
        Objects.requireNonNull(ordered, "ordered");
        Objects.requireNonNull(presetIdsOf, "presetIdsOf");
        BuildsOn order = BuildsOn.of(ordered);
        Map<String, PackUnderResolution> byId = firstById(ordered);
        Map<String, List<PackUnderResolution>> holders = new LinkedHashMap<>();
        for (PackUnderResolution pack : ordered) {
            for (String presetId : new LinkedHashSet<>(presetIdsOf.apply(pack))) {
                holders.computeIfAbsent(presetId, key -> new ArrayList<>()).add(pack);
            }
        }
        List<Refusal> faults = new ArrayList<>();
        for (PackUnderResolution declarer : ordered) {
            for (PackOverride entry : declarer.descriptor().overrides()) {
                if (entry instanceof PackOverride.PresetReplacement preset) {
                    presetEntryFault(declarer, preset, order, byId, holders).ifPresent(faults::add);
                }
            }
        }
        for (Map.Entry<String, List<PackUnderResolution>> held : holders.entrySet()) {
            String presetId = held.getKey();
            List<PackUnderResolution> packs = held.getValue();
            for (PackUnderResolution holder : packs) {
                for (PackUnderResolution replaced : order.directlyBelow(holder, packs)) {
                    if (!replacesPreset(holder, presetId, replaced)) {
                        faults.add(new Refusal(
                                Failure.SIBLING_CONFLICT,
                                named(holder, replaced),
                                label(holder) + " redefines the preset `" + presetId + "` of " + label(replaced)
                                        + ", a pack it builds on, without a preset replacement entry; declare an"
                                        + " overrides entry {preset: " + presetId + ", replaces: "
                                        + replaced.descriptor().packId() + ", version: "
                                        + replaced.descriptor().packVersion() + "} to replace its selection"));
                    }
                }
            }
            for (int later = 1; later < packs.size(); later++) {
                for (int earlier = 0; earlier < later; earlier++) {
                    PackUnderResolution first = packs.get(earlier);
                    PackUnderResolution second = packs.get(later);
                    if (!order.on(first, second) && !order.on(second, first)) {
                        faults.add(new Refusal(
                                Failure.SIBLING_CONFLICT,
                                named(second, first),
                                labels(List.of(first, second)) + " both hold the preset `" + presetId
                                        + "`, and neither builds on the other; declare depends_on between them, or"
                                        + " keep one copy"));
                    }
                }
            }
        }
        return faults;
    }

    /** Whether a holder declares a preset replacement entry naming a pack's copy of a preset. */
    private static boolean replacesPreset(PackUnderResolution holder, String presetId, PackUnderResolution replaced) {
        return holder.descriptor().overrides().stream()
                .filter(PackOverride.PresetReplacement.class::isInstance)
                .map(PackOverride.PresetReplacement.class::cast)
                .anyMatch(entry -> entry.preset().equals(presetId)
                        && entry.replaces().equals(replaced.descriptor().packId()));
    }

    /** The fault of one preset replacement entry that cannot stand, if any (DC-16, DC-17). */
    private static Optional<Refusal> presetEntryFault(
            PackUnderResolution declarer,
            PackOverride.PresetReplacement entry,
            BuildsOn order,
            Map<String, PackUnderResolution> byId,
            Map<String, List<PackUnderResolution>> holders) {
        List<PackUnderResolution> held = holders.getOrDefault(entry.preset(), List.of());
        PackUnderResolution replaced = byId.get(entry.replaces());
        List<RefusalPack> named = replaced == null ? named(declarer) : named(declarer, replaced);
        String declares = label(declarer) + " declares that its copy of the preset `" + entry.preset()
                + "` replaces the copy of "
                + (replaced == null ? "pack `" + entry.replaces() + "`" : label(replaced)) + ", but ";
        if (!held.contains(declarer)) {
            return Optional.of(
                    new Refusal(Failure.SIBLING_CONFLICT, named, declares + "it holds no copy of the preset"));
        }
        if (replaced == null || !order.on(declarer, replaced)) {
            return Optional.of(new Refusal(
                    Failure.SIBLING_CONFLICT,
                    named,
                    declares + "it does not build on that pack; a pack replaces only a copy of a pack it depends on"
                            + " over depends_on or parent_pack"));
        }
        if (!held.contains(replaced)) {
            return Optional.of(
                    new Refusal(Failure.SIBLING_CONFLICT, named, declares + "that pack holds no copy of the preset"));
        }
        return Optional.empty();
    }

    /**
     * The identity an artifact reference names: its bare URN. The {@code <pack>::} qualifier is split off by
     * {@link PackQualifiedReference}, the one parser, and is not part of the identity, since a pack is provenance
     * (ADR-0048 decision 10). A reference that is no URN of a known kind is its own key, so it never contests anything
     * but itself.
     */
    private static String bare(String reference) {
        try {
            PackQualifiedReference parsed = PackQualifiedReference.parse(reference);
            return parsed.asUrn().map(Urn::toString).orElse(parsed.urn());
        } catch (IllegalArgumentException malformed) {
            return reference;
        }
    }

    private static Map<String, PackUnderResolution> indexById(List<PackUnderResolution> packs) {
        Map<String, PackUnderResolution> byId = new HashMap<>();
        for (PackUnderResolution pack : packs) {
            PackUnderResolution previous = byId.putIfAbsent(pack.descriptor().packId(), pack);
            if (previous != null) {
                throw new Refusal(
                        Failure.DUPLICATE_ID,
                        named(pack, previous),
                        labels(List.of(previous, pack)) + " both declare the pack_id "
                                + pack.descriptor().packId());
            }
        }
        return byId;
    }

    /**
     * Every pack whose descriptor declares a {@code pack_id} an earlier pack of the stable order declares, each named
     * with the first holder.
     */
    private static List<Refusal> duplicateIds(List<PackUnderResolution> ordered) {
        List<Refusal> faults = new ArrayList<>();
        Map<String, PackUnderResolution> byId = new HashMap<>();
        for (PackUnderResolution pack : ordered) {
            PackUnderResolution previous = byId.putIfAbsent(pack.descriptor().packId(), pack);
            if (previous != null) {
                faults.add(new Refusal(
                        Failure.DUPLICATE_ID,
                        named(pack, previous),
                        labels(List.of(previous, pack)) + " both declare the pack_id "
                                + pack.descriptor().packId()));
            }
        }
        return faults;
    }

    /** The packs by descriptor {@code pack_id}, the first holder of a duplicated id standing for it. */
    private static Map<String, PackUnderResolution> firstById(List<PackUnderResolution> ordered) {
        Map<String, PackUnderResolution> byId = new HashMap<>();
        ordered.forEach(pack -> byId.putIfAbsent(pack.descriptor().packId(), pack));
        return byId;
    }

    /** Every pack that declares a name an earlier pack of the stable order declares, each named with the first. */
    private static List<Refusal> nameConflicts(List<PackUnderResolution> ordered) {
        List<Refusal> faults = new ArrayList<>();
        Map<String, PackUnderResolution> byName = new HashMap<>();
        for (PackUnderResolution pack : ordered) {
            String name = pack.descriptor().name();
            PackUnderResolution previous = byName.putIfAbsent(name, pack);
            if (previous != null) {
                faults.add(new Refusal(
                        Failure.NAME_CONFLICT,
                        named(pack, previous),
                        labels(List.of(previous, pack)) + " both declare the name `" + name + "`"));
            }
        }
        return faults;
    }

    /**
     * Judges the edges one pack must be placed after: its {@code depends_on} targets and its {@code parent_pack}, each
     * checked as the compose checks it, in that order. Both are edges of the order and of the cycle check, so a parent
     * cycle is {@link Failure#CYCLE}. An edge to a pack that is there, out of range included, joins
     * {@code placedAfter}; an edge to the pack itself or to a pack no one declares does not,
     * since it is refused on its own and orders nothing.
     *
     * @param pack the pack
     * @param byId the packs of the compose, by descriptor {@code pack_id}
     * @param placedAfter receives the {@code pack_id}s the pack is placed after
     * @return the faults of its edges
     */
    private static List<Refusal> dependenciesOf(
            PackUnderResolution pack, Map<String, PackUnderResolution> byId, List<String> placedAfter) {
        List<Refusal> faults = new ArrayList<>();
        for (PackDependency dependency : pack.descriptor().dependencies()) {
            String targetId = dependency.packId();
            if (targetId.equals(pack.descriptor().packId())) {
                faults.add(new Refusal(Failure.CYCLE, named(pack), label(pack) + " depends on itself"));
                continue;
            }
            PackUnderResolution target = byId.get(targetId);
            if (target == null) {
                faults.add(new Refusal(
                        Failure.UNKNOWN_DEPENDENCY,
                        named(pack),
                        label(pack) + " depends on pack `" + targetId + "`, which no configured pack declares",
                        List.of(new PackUlid(targetId))));
                continue;
            }
            if (!admits(dependency, target)) {
                faults.add(new Refusal(
                        Failure.OUT_OF_RANGE,
                        named(pack, target),
                        label(pack) + " requires " + label(target) + " in range `" + dependency.range()
                                + "`, but `" + target.descriptor().name() + "` is at version "
                                + target.descriptor().packVersion()));
            }
            placedAfter.add(targetId);
        }
        Optional<String> parent = pack.descriptor().parentPack();
        if (parent.isPresent()) {
            parentFault(pack, parent.get(), byId, placedAfter).ifPresent(faults::add);
        }
        return faults;
    }

    /** The fault of a pack's {@code parent_pack} edge, if any; the parent, when it is there, joins the order. */
    private static Optional<Refusal> parentFault(
            PackUnderResolution pack, String parent, Map<String, PackUnderResolution> byId, List<String> placedAfter) {
        if (parent.equals(pack.descriptor().packId())) {
            return Optional.of(
                    new Refusal(Failure.CYCLE, named(pack), label(pack) + " names itself as its parent_pack"));
        }
        PackUnderResolution parentPack = byId.get(parent);
        if (parentPack == null) {
            return Optional.of(new Refusal(
                    Failure.PARENT_UNRESOLVED,
                    named(pack),
                    label(pack) + " names parent_pack `" + parent + "`, which no configured pack declares",
                    List.of(new PackUlid(parent))));
        }
        // The parent is an ordering and cycle edge as a dependency is: the child merges after the pack it extends.
        if (!placedAfter.contains(parent)) {
            placedAfter.add(parent);
        }
        return Optional.empty();
    }

    private static boolean admits(PackDependency dependency, PackUnderResolution target) {
        return Pep440Range.admits(dependency.range(), target.descriptor().packVersion());
    }

    /** The packs Kahn's pass placed, in merge order, and a {@link Failure#CYCLE} for each cycle it left behind. */
    private record OrderAndCycles(List<PackUnderResolution> order, List<Refusal> cycles) {}

    private static OrderAndCycles orderAndCycles(
            List<PackUnderResolution> packs,
            Map<String, PackUnderResolution> byId,
            Map<String, List<String>> dependenciesByPack) {
        // A priority queue on the stable order, not a FIFO: of the packs whose dependencies are placed, the smallest by
        // configured id comes next, so the order depends only on the packs and their edges, never on input order.
        PackGraph.Ordering<PackUnderResolution> ordering = PackGraph.topologicalOrder(
                packs,
                pack -> pack.descriptor().packId(),
                dependenciesByPack,
                STABLE_ORDER,
                id -> Objects.requireNonNull(byId.get(id), "a dependent is in the compose"));
        List<PackUnderResolution> ordered = ordering.placed();
        List<Refusal> cycles = new ArrayList<>();
        if (!ordering.leftover().isEmpty()) {
            Set<String> placed = new LinkedHashSet<>();
            ordered.forEach(pack -> placed.add(pack.descriptor().packId()));
            for (List<String> ids : PackGraph.leftoverCycles(placed, dependenciesByPack)) {
                List<PackUnderResolution> cycle = ids.stream()
                        .map(id -> Objects.requireNonNull(byId.get(id), "a leftover pack is in the compose"))
                        .toList();
                String path = cycle.stream()
                        .map(member -> "`" + member.descriptor().name() + "`")
                        .collect(java.util.stream.Collectors.joining(" -> "));
                cycles.add(new Refusal(
                        Failure.CYCLE,
                        named(cycle.toArray(PackUnderResolution[]::new)),
                        label(cycle.getFirst()) + " is on a dependency cycle: " + path + " -> `"
                                + cycle.getFirst().descriptor().name() + "`"));
            }
        }
        return new OrderAndCycles(ordered, cycles);
    }

    // ---- how a refusal names a pack -----------------------------------------------------------------------------

    private static RefusalPack refusalPack(PackUnderResolution pack) {
        return new RefusalPack(
                pack.descriptorId(), pack.configured().id(), pack.descriptor().name());
    }

    /** The pack as a sentence names it: {@code `name` (pack_id)}. */
    private static String tag(PackUnderResolution pack) {
        return "`" + pack.descriptor().name() + "` (" + pack.descriptor().packId() + ")";
    }

    /** The pack as a sentence names it: {@code pack `name` (pack_id)}. */
    private static String label(PackUnderResolution pack) {
        return "pack " + tag(pack);
    }

    private static String labels(List<PackUnderResolution> packs) {
        return "packs "
                + packs.stream()
                        .map(PackCompositionResolver::tag)
                        .collect(java.util.stream.Collectors.joining(" and "));
    }

    private static String nameOf(String packId, Map<String, PackUnderResolution> byId) {
        PackUnderResolution pack = byId.get(packId);
        return pack == null ? packId : pack.descriptor().name();
    }

    private static List<RefusalPack> concat(List<RefusalPack> first, List<RefusalPack> second) {
        List<RefusalPack> both = new ArrayList<>(first);
        both.addAll(second);
        return both;
    }

    private static List<RefusalPack> named(PackUnderResolution... packs) {
        return Arrays.stream(packs).map(PackCompositionResolver::refusalPack).toList();
    }
}
