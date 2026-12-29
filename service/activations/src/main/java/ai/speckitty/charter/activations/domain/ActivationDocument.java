package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import org.jspecify.annotations.Nullable;

/**
 * The activation document (the contract's {@code ActivationConfig}, ADR-0020 D4): the state a client authors for one
 * active charter, held in its canonical form (FR-005). Immutable; equal by content.
 *
 * <ul>
 *   <li>The document is {@code ⟨packs, selected, deactivated, environment, authoritySource, projectWide⟩} at
 *       {@code schemaVersion} 2 (one kind model, IC-20): its kinds are the {@linkplain ArtifactKind#activatable() activatable} ones, {@code mission_type}
 *       included, which is selected and denied like any other kind. There is no kind gate and no separate mission type
 *       set.
 *   <li>An allow list absent and an allow list {@code []} both mean none of the kind (rule W2, ADR-0053 decision 10),
 *       and they are one document: an emptied or empty allow list is left out of the canonical form, so a client that
 *       sends {@code []} for a kind it read as absent keeps the revision (FR-042, decision
 *       {@code DM-01M6RN62PPCMSH6M54D2HXYZEQ}).
 *   <li>Allow lists and deny lists are sorted by code point and deduplicated; {@code packs} keeps its written (merge)
 *       order, each pack once, and is never absent: an activation names its root packs (ruling B3-4, #704).
 *   <li>A deny list is never empty: the builder refuses an empty one with a violation, and {@link #withoutDeny} drops
 *       a list it empties. An empty {@code selected} or {@code deactivated} object is left out of the canonical form.
 *   <li>{@code projectWide} names adopted artifacts that hold for all the activation's work (ADR-0098). It never
 *       changes what is in force. An empty list, and an empty object, are left out as an absent one is.
 * </ul>
 *
 * <p>The document is built by {@link Builder}, the one place shape violations are made, so the inbound adapter and
 * {@link DocumentRules} agree on them. Whether the ids name what the closure holds is {@link DocumentRules}' question.
 */
public final class ActivationDocument {

    /** The document shape version this service writes; a stored version 1 document is upgraded on read. */
    public static final int SCHEMA_VERSION = 2;

    /** Lists sort by Unicode code point, as the contract's canonical form says. */
    public static final Comparator<String> CODE_POINT_ORDER = ActivationDocument::compareCodePoints;

    /** The kinds {@code projectWide} may name (ADR-0098 decision 1). */
    public static final Set<ArtifactKind> PROJECT_WIDE_KINDS = Collections.unmodifiableSet(EnumSet.of(
            ArtifactKind.DIRECTIVE,
            ArtifactKind.TACTIC,
            ArtifactKind.PARADIGM,
            ArtifactKind.PROCEDURE,
            ArtifactKind.STYLEGUIDE));

    private final int schemaVersion;
    private final List<PackRef> packs;
    private final Map<ArtifactKind, SortedSet<String>> selected;
    private final Map<ArtifactKind, SortedSet<String>> deactivated;
    private final SortedMap<String, SortedSet<String>> facts;
    private final Optional<String> authoritySource;
    private final Map<ArtifactKind, SortedSet<String>> projectWide;

    private ActivationDocument(Builder builder) {
        this.schemaVersion = builder.schemaVersion;
        this.packs = List.copyOf(Objects.requireNonNull(builder.packs, "packs"));
        this.selected = frozenLists(withoutEmpty(builder.selected));
        this.deactivated = frozenLists(builder.deactivated);
        this.facts = frozenFacts(builder.facts);
        this.authoritySource = Optional.ofNullable(builder.authoritySource);
        this.projectWide = frozenLists(withoutEmpty(builder.projectWide));
    }

    /**
     * A builder of a document; its {@linkplain Builder#packs packs} must be given before it is built.
     *
     * @return the builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * The document shape version.
     *
     * @return {@link #SCHEMA_VERSION}
     */
    public int schemaVersion() {
        return schemaVersion;
    }

    /**
     * The packs the activation builds on, in merge order.
     *
     * @return the packs, never empty
     */
    public List<PackRef> packs() {
        return packs;
    }

    /**
     * The registered ids of the packs the activation builds on, in merge order: the roots of its closure.
     *
     * @return the ids, never empty
     */
    public List<PackIdentifier> packIds() {
        return packs.stream().map(PackRef::packId).toList();
    }

    /**
     * The facts the project establishes about its environment (I-1, D3): each facet, as stored ({@code <pack>::<id>}
     * once {@link DocumentRules#normalize} has qualified it), with the values stated for it. A facet with no value is
     * left out; no fact is stated by default.
     *
     * @return the facts by facet, sorted by code point, unmodifiable
     */
    public SortedMap<String, SortedSet<String>> facts() {
        return facts;
    }

    /**
     * Where the holders of the authority kinds the closure's definitions declare, and their delegations, are found for
     * this activation's context (ADR-0097 decision 3): the {@code uri} of {@code authoritySource}, an identifier of the
     * source. Charter stores and serves it, and never fetches, resolves or checks what it names; how to reach it, and
     * with which credentials, is the consumer's configuration.
     *
     * @return the source's uri, empty when the activation names none
     */
    public Optional<String> authoritySource() {
        return authoritySource;
    }

    /**
     * The document with its established facts replaced; used to store each facet by its qualified name
     * ({@link DocumentRules#normalize}).
     *
     * @param newFacts the facts by facet
     * @return the new document
     */
    public ActivationDocument withFacts(Map<String, ? extends Collection<String>> newFacts) {
        Builder builder = toBuilder();
        builder.facts.clear();
        newFacts.forEach((facet, values) -> builder.facts.put(facet, List.copyOf(values)));
        return new ActivationDocument(builder);
    }

    /**
     * The allow lists: a kind present holds its ids, never none; a kind missing selects none of the kind.
     *
     * @return the allow lists by kind, unmodifiable
     */
    public Map<ArtifactKind, SortedSet<String>> selected() {
        return selected;
    }

    /**
     * One kind's allow list.
     *
     * @param kind the kind
     * @return the ids, never none; empty when the document selects none of the kind
     */
    public Optional<SortedSet<String>> selected(ArtifactKind kind) {
        return Optional.ofNullable(selected.get(kind));
    }

    /**
     * The deny lists, never empty.
     *
     * @return the deny lists by kind, unmodifiable
     */
    public Map<ArtifactKind, SortedSet<String>> deactivated() {
        return deactivated;
    }

    /**
     * One kind's deny list.
     *
     * @param kind the kind
     * @return the ids; empty when the document denies nothing of the kind
     */
    public SortedSet<String> deactivated(ArtifactKind kind) {
        return deactivated.getOrDefault(kind, Collections.emptySortedSet());
    }

    /**
     * The adopted artifacts the activation names as holding for all its work (ADR-0098): roots of the project-wide part
     * of a context read while they are in force. An entry changes nothing about what is in force.
     *
     * @return the ids by kind, never an empty list, unmodifiable
     */
    public Map<ArtifactKind, SortedSet<String>> projectWide() {
        return projectWide;
    }

    /**
     * {@link #projectWide()} as references.
     *
     * @return the named artifacts
     */
    public Set<ArtifactRef> projectWideRefs() {
        return ActivationChange.refs(projectWide);
    }

    /**
     * The document with its project-wide lists replaced; a list left empty is left out.
     *
     * @param newProjectWide the lists by kind
     * @return the new document
     */
    public ActivationDocument withProjectWide(Map<ArtifactKind, ? extends Collection<String>> newProjectWide) {
        Builder builder = toBuilder();
        builder.projectWide.clear();
        newProjectWide.forEach((kind, ids) -> builder.projectWide.put(kind, frozenToTree(ids)));
        return new ActivationDocument(builder);
    }

    /**
     * The document with its packs replaced; every other member as it was.
     *
     * @param newPacks the packs, in merge order, each once
     * @return the new document
     */
    public ActivationDocument withPacks(List<PackRef> newPacks) {
        Builder builder = toBuilder();
        builder.packs = newPacks;
        return new ActivationDocument(builder);
    }

    /**
     * The document with one more deny entry.
     *
     * @param kind an activatable kind
     * @param id the artifact's declared id
     * @return the new document
     */
    public ActivationDocument withDeny(ArtifactKind kind, String id) {
        Builder builder = toBuilder();
        builder.deactivated
                .computeIfAbsent(kind, k -> new TreeSet<>(CODE_POINT_ORDER))
                .add(id);
        return new ActivationDocument(builder);
    }

    /**
     * The document without one deny entry; a deny list it empties is dropped (reactivate).
     *
     * @param kind the kind
     * @param id the artifact's declared id
     * @return the new document
     */
    public ActivationDocument withoutDeny(ArtifactKind kind, String id) {
        Builder builder = toBuilder();
        Optional.ofNullable(builder.deactivated.get(kind)).ifPresent(ids -> ids.remove(id));
        builder.deactivated.values().removeIf(Set::isEmpty);
        return new ActivationDocument(builder);
    }

    /**
     * The document with one more allow entry; an absent allow list becomes the list of that one id.
     *
     * @param kind an activatable kind
     * @param id the artifact's declared id
     * @return the new document
     */
    public ActivationDocument withSelected(ArtifactKind kind, String id) {
        Builder builder = toBuilder();
        builder.selected
                .computeIfAbsent(kind, k -> new TreeSet<>(CODE_POINT_ORDER))
                .add(id);
        return new ActivationDocument(builder);
    }

    /**
     * The document without one allow entry (unselect): the id leaves its kind's allow list, and a list it empties is
     * left out, as an absent one is (none of the kind either way).
     *
     * @param kind an activatable kind
     * @param id the artifact's declared id
     * @return the new document
     */
    public ActivationDocument withoutSelected(ArtifactKind kind, String id) {
        Builder builder = toBuilder();
        Optional.ofNullable(builder.selected.get(kind)).ifPresent(ids -> ids.remove(id));
        return new ActivationDocument(builder);
    }

    /**
     * The document with its allow and deny lists replaced, each id as given; used to store every spelling of an id as
     * the declared one ({@link DocumentRules#normalize}).
     *
     * @param newSelected the allow lists
     * @param newDeactivated the deny lists
     * @return the new document
     */
    public ActivationDocument withLists(
            Map<ArtifactKind, ? extends Collection<String>> newSelected,
            Map<ArtifactKind, ? extends Collection<String>> newDeactivated) {
        Builder builder = toBuilder();
        builder.selected.clear();
        builder.deactivated.clear();
        newSelected.forEach((kind, ids) -> builder.selected.put(kind, frozenToTree(ids)));
        newDeactivated.forEach((kind, ids) -> builder.deactivated.put(kind, frozenToTree(ids)));
        return new ActivationDocument(builder);
    }

    private static SortedSet<String> frozenToTree(Collection<String> ids) {
        TreeSet<String> sorted = new TreeSet<>(CODE_POINT_ORDER);
        sorted.addAll(ids);
        return sorted;
    }

    /**
     * The canonical form as a value tree for {@link Jcs}: members in the schema's order, absent members left out, an
     * empty allow list and an empty {@code selected} or {@code deactivated} object left out, and an
     * empty {@code environment} left out. An absent {@code authoritySource} is left out, so a document that names none
     * keeps the revision it had before the member existed; so is an absent or empty {@code projectWide}.
     *
     * @return the tree, unmodifiable
     */
    public Map<String, Object> toCanonicalTree() {
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("schemaVersion", schemaVersion);
        tree.put("packs", packs.stream().map(PackRef::toCanonicalTree).toList());
        putKindLists(tree, "selected", selected);
        putKindLists(tree, "deactivated", deactivated);
        if (!facts.isEmpty()) {
            List<Map<String, Object>> statements = new ArrayList<>();
            facts.forEach((facet, values) -> {
                Map<String, Object> statement = new LinkedHashMap<>();
                statement.put("facet", facet);
                statement.put("values", List.copyOf(values));
                statements.add(statement);
            });
            tree.put("environment", Map.of("facts", statements));
        }
        authoritySource.ifPresent(uri -> tree.put("authoritySource", Map.of("uri", uri)));
        putKindLists(tree, "projectWide", projectWide);
        return Collections.unmodifiableMap(tree);
    }

    /**
     * The revision: {@code sha256:} over the RFC 8785 serialization of {@link #toCanonicalTree()}.
     *
     * @return the revision
     */
    public Revision revision() {
        return Revision.of(Jcs.canonical(toCanonicalTree()));
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof ActivationDocument that && toCanonicalTree().equals(that.toCanonicalTree());
    }

    @Override
    public int hashCode() {
        return toCanonicalTree().hashCode();
    }

    /** The canonical JSON text. */
    @Override
    public String toString() {
        return new String(Jcs.canonical(toCanonicalTree()), StandardCharsets.UTF_8);
    }

    private Builder toBuilder() {
        Builder builder = new Builder();
        builder.packs = packs;
        builder.authoritySource = authoritySource.orElse(null);
        facts.forEach((facet, values) -> builder.facts.put(facet, List.copyOf(values)));
        selected.forEach((kind, ids) -> builder.selected.put(kind, new TreeSet<>(ids)));
        deactivated.forEach((kind, ids) -> builder.deactivated.put(kind, new TreeSet<>(ids)));
        projectWide.forEach((kind, ids) -> builder.projectWide.put(kind, new TreeSet<>(ids)));
        return builder;
    }

    private static void putKindLists(
            Map<String, Object> tree, String member, Map<ArtifactKind, SortedSet<String>> lists) {
        if (lists.isEmpty()) {
            return;
        }
        Map<String, Object> byToken = new LinkedHashMap<>();
        lists.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(ArtifactKind::token, CODE_POINT_ORDER)))
                .forEach(list -> byToken.put(list.getKey().token(), List.copyOf(list.getValue())));
        tree.put(member, byToken);
    }

    private static SortedMap<String, SortedSet<String>> frozenFacts(Map<String, List<String>> written) {
        TreeMap<String, SortedSet<String>> out = new TreeMap<>(CODE_POINT_ORDER);
        written.forEach((facet, values) -> {
            if (!values.isEmpty()) {
                out.computeIfAbsent(facet, f -> new TreeSet<>(CODE_POINT_ORDER)).addAll(values);
            }
        });
        out.replaceAll((facet, values) -> Collections.unmodifiableSortedSet(values));
        return Collections.unmodifiableSortedMap(out);
    }

    private static SortedSet<String> frozen(Collection<String> ids) {
        TreeSet<String> sorted = new TreeSet<>(CODE_POINT_ORDER);
        sorted.addAll(ids);
        return Collections.unmodifiableSortedSet(sorted);
    }

    private static Map<ArtifactKind, SortedSet<String>> withoutEmpty(Map<ArtifactKind, SortedSet<String>> lists) {
        Map<ArtifactKind, SortedSet<String>> kept = new EnumMap<>(ArtifactKind.class);
        lists.forEach((kind, ids) -> {
            if (!ids.isEmpty()) {
                kept.put(kind, ids);
            }
        });
        return kept;
    }

    private static Map<ArtifactKind, SortedSet<String>> frozenLists(Map<ArtifactKind, SortedSet<String>> lists) {
        Map<ArtifactKind, SortedSet<String>> copy = new EnumMap<>(ArtifactKind.class);
        lists.forEach((kind, ids) -> copy.put(kind, frozen(ids)));
        return Collections.unmodifiableMap(copy);
    }

    private static int compareCodePoints(String left, String right) {
        int i = 0;
        int j = 0;
        while (i < left.length() && j < right.length()) {
            int a = left.codePointAt(i);
            int b = right.codePointAt(j);
            if (a != b) {
                return Integer.compare(a, b);
            }
            i += Character.charCount(a);
            j += Character.charCount(b);
        }
        return Integer.compare(left.length() - i, right.length() - j);
    }

    /**
     * A document built, the shape violations met on the way (ADR-0020 D10), and the lists as the request body wrote them,
     * so that every violation points into the body (RFC 6901). The document is always built: a part with a shape
     * violation is left out of it, and out of the written form.
     *
     * @param document the document
     * @param violations the shape violations, in the order met; empty when the shape is valid
     * @param written the lists as written, which {@link DocumentRules} indexes
     */
    public record Built(ActivationDocument document, List<RefusalViolation> violations, Written written) {

        /**
         * Copies the violations.
         *
         * @param document the document
         * @param violations the shape violations
         * @param written the lists as written
         */
        public Built {
            Objects.requireNonNull(document, "document");
            Objects.requireNonNull(written, "written");
            violations = List.copyOf(violations);
        }

        /**
         * A document with no written form of its own, such as one a per-artifact write derives: its canonical lists
         * stand in for the written ones, so a pointer indexes the canonical document.
         *
         * @param document the document
         * @param violations the shape violations
         */
        public Built(ActivationDocument document, List<RefusalViolation> violations) {
            this(document, violations, Written.canonical(document));
        }
    }

    /**
     * The lists of a request body in the order written, duplicates included, for the members whose ids
     * {@link DocumentRules} checks against the closure.
     *
     * @param packs the packs as written, a repeated pack included
     * @param selected the allow lists as written, per kind the document keeps
     * @param deactivated the deny lists as written, per kind the document keeps
     * @param projectWide the project-wide lists as written, per kind the document keeps
     */
    public record Written(
            List<PackRef> packs,
            Map<ArtifactKind, List<String>> selected,
            Map<ArtifactKind, List<String>> deactivated,
            Map<ArtifactKind, List<String>> projectWide) {

        /**
         * Copies every list.
         *
         * @param packs the packs
         * @param selected the allow lists
         * @param deactivated the deny lists
         * @param projectWide the project-wide lists
         */
        public Written {
            packs = List.copyOf(packs);
            selected = copyOfLists(selected);
            deactivated = copyOfLists(deactivated);
            projectWide = copyOfLists(projectWide);
        }

        /**
         * A document's canonical lists, standing in for a written form it does not have.
         *
         * @param document the document
         * @return its canonical lists
         */
        public static Written canonical(ActivationDocument document) {
            return new Written(
                    document.packs(),
                    copyOfLists(document.selected()),
                    copyOfLists(document.deactivated()),
                    copyOfLists(document.projectWide()));
        }

        private static Map<ArtifactKind, List<String>> copyOfLists(
                Map<ArtifactKind, ? extends Collection<String>> lists) {
            Map<ArtifactKind, List<String>> copy = new EnumMap<>(ArtifactKind.class);
            lists.forEach((kind, ids) -> copy.put(kind, List.copyOf(ids)));
            return Collections.unmodifiableMap(copy);
        }
    }

    /**
     * Builds a document, one method per member, collecting shape violations rather than throwing on them:
     * {@code unknown_kind} for a kind that is not {@linkplain ArtifactKind#activatable() activatable},
     * {@code duplicate_pack} for a pack named twice and {@code empty_deny_list} for a deny list written empty. Shapes
     * the contract's schema already refuses ({@code schemaVersion} other than 2, an absent or empty {@code packs} list)
     * are programming errors here and throw.
     * Every pointer indexes the body as written; {@link Built#written()} keeps the written lists for
     * {@link DocumentRules}.
     */
    public static final class Builder {

        /** The most characters an authority source's {@code uri} has (the contract's {@code maxLength}). */
        public static final int AUTHORITY_SOURCE_MAX = 2048;

        // The contract's pattern: white space is what ECMA-262 counts as such, which Java's \s alone does not.
        private static final java.util.regex.Pattern AUTHORITY_SOURCE_URI = java.util.regex.Pattern.compile(
                "[A-Za-z][A-Za-z0-9+.-]*:[^\\s\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]+");

        private int schemaVersion = SCHEMA_VERSION;
        private @Nullable List<PackRef> packs;
        private final Map<String, List<String>> facts = new LinkedHashMap<>();
        private @Nullable String authoritySource;
        private final Map<ArtifactKind, SortedSet<String>> selected = new EnumMap<>(ArtifactKind.class);
        private final Map<ArtifactKind, SortedSet<String>> deactivated = new EnumMap<>(ArtifactKind.class);
        private final Map<ArtifactKind, SortedSet<String>> projectWide = new EnumMap<>(ArtifactKind.class);
        private final List<RefusalViolation> violations = new ArrayList<>();
        private List<PackRef> writtenPacks = List.of();
        private final Map<ArtifactKind, List<String>> writtenSelected = new EnumMap<>(ArtifactKind.class);
        private final Map<ArtifactKind, List<String>> writtenDeactivated = new EnumMap<>(ArtifactKind.class);
        private final Map<ArtifactKind, List<String>> writtenProjectWide = new EnumMap<>(ArtifactKind.class);

        private Builder() {}

        /**
         * The document shape version.
         *
         * @param version the version
         * @return this builder
         * @throws IllegalArgumentException when the version is not {@link #SCHEMA_VERSION}
         */
        public Builder schemaVersion(int version) {
            if (version != SCHEMA_VERSION) {
                throw new IllegalArgumentException(
                        "The activation document shape version is " + SCHEMA_VERSION + ", not " + version + ".");
            }
            this.schemaVersion = version;
            return this;
        }

        /**
         * The packs, in merge order; a pack named again is a {@code duplicate_pack} violation and left out.
         *
         * @param written the packs as written, not empty
         * @return this builder
         * @throws IllegalArgumentException when the list is empty
         */
        public Builder packs(List<PackRef> written) {
            if (written.isEmpty()) {
                throw new IllegalArgumentException("An activation's packs list is not empty.");
            }
            List<PackRef> kept = new ArrayList<>();
            Set<PackIdentifier> seen = new HashSet<>();
            for (int i = 0; i < written.size(); i++) {
                keepOnce(written.get(i), i, seen, kept);
            }
            this.packs = kept;
            this.writtenPacks = List.copyOf(written);
            return this;
        }

        private void keepOnce(PackRef pack, int index, Set<PackIdentifier> seen, List<PackRef> kept) {
            if (seen.add(pack.packId())) {
                kept.add(pack);
                return;
            }
            violations.add(new RefusalViolation(
                    "/packs/" + index + "/packId",
                    "duplicate_pack",
                    "The pack '" + pack.packId().value() + "' is named more than once."));
        }

        /**
         * One established fact (I-1, D3): the values stated for a facet, as written ({@code <id>} or
         * {@code <pack>::<id>}). A facet written twice keeps the union of its values. Whether the facet and its values
         * exist in the closure is {@link DocumentRules}' question.
         *
         * @param facet the facet as written
         * @param values the values as written
         * @return this builder
         */
        public Builder fact(String facet, Collection<String> values) {
            facts.computeIfAbsent(facet, f -> new ArrayList<>()).addAll(values);
            return this;
        }

        /**
         * The activation's authority source (ADR-0097 decision 3): the {@code uri} that identifies it, as written. A
         * {@code uri} that is not the contract's form (a scheme, a colon and no whitespace, at most
         * {@value #AUTHORITY_SOURCE_MAX} characters) is an {@code invalid_value} violation at
         * {@code /authoritySource/uri} and is left out, so a stored file that breaks it is refused as any other shape
         * break is. The document never fetches or resolves it.
         *
         * @param uri the source's uri
         * @return this builder
         */
        public Builder authoritySource(String uri) {
            Objects.requireNonNull(uri, "uri");
            if (uri.codePointCount(0, uri.length()) > AUTHORITY_SOURCE_MAX
                    || !AUTHORITY_SOURCE_URI.matcher(uri).matches()) {
                violations.add(new RefusalViolation(
                        "/authoritySource/uri",
                        "invalid_value",
                        "The authority source's uri is an absolute URI: a scheme, a colon and no whitespace, at most "
                                + AUTHORITY_SOURCE_MAX + " characters."));
                return this;
            }
            this.authoritySource = uri;
            return this;
        }

        /**
         * One kind's allow list; a kind that is not activatable is an {@code unknown_kind} violation and left out. An
         * empty list is none of the kind, as an absent one is, and is left out of the document (it stays in the
         * written form, which only indexes ids).
         *
         * @param kind the kind
         * @param ids the ids as written; empty for {@code []}
         * @return this builder
         */
        public Builder selected(ArtifactKind kind, Collection<String> ids) {
            if (knownKind(kind, "/selected/" + kind.token())) {
                selected.put(kind, frozen(ids));
                writtenSelected.put(kind, List.copyOf(ids));
            }
            return this;
        }

        /**
         * One kind's deny list; an empty one is an {@code empty_deny_list} violation, and a kind that is not
         * activatable an {@code unknown_kind} one; either is left out.
         *
         * @param kind the kind
         * @param ids the ids as written
         * @return this builder
         */
        public Builder deactivated(ArtifactKind kind, Collection<String> ids) {
            String pointer = "/deactivated/" + kind.token();
            if (knownKind(kind, pointer) && nonEmptyDenyList(ids, pointer)) {
                deactivated.put(kind, frozen(ids));
                writtenDeactivated.put(kind, List.copyOf(ids));
            }
            return this;
        }

        /**
         * One kind's project-wide list (ADR-0098); a kind outside {@link #PROJECT_WIDE_KINDS} is an
         * {@code unknown_kind} violation and left out. An empty list names none, as an absent one does.
         *
         * @param kind the kind
         * @param ids the ids as written
         * @return this builder
         */
        public Builder projectWide(ArtifactKind kind, Collection<String> ids) {
            if (!PROJECT_WIDE_KINDS.contains(kind)) {
                violations.add(new RefusalViolation(
                        "/projectWide/" + kind.token(),
                        "unknown_kind",
                        "projectWide names no '" + kind.token() + "' artifacts."));
                return this;
            }
            projectWide.put(kind, frozen(ids));
            writtenProjectWide.put(kind, List.copyOf(ids));
            return this;
        }

        private boolean knownKind(ArtifactKind kind, String pointer) {
            if (kind.activatable()) {
                return true;
            }
            violations.add(new RefusalViolation(
                    pointer, "unknown_kind", "An activation names no '" + kind.token() + "' artifacts."));
            return false;
        }

        private boolean nonEmptyDenyList(Collection<String> ids, String pointer) {
            if (!ids.isEmpty()) {
                return true;
            }
            violations.add(new RefusalViolation(
                    pointer, "empty_deny_list", "A deny list is never empty: leave the kind out instead."));
            return false;
        }

        /**
         * The document, and the shape violations met.
         *
         * @return the built document
         * @throws IllegalStateException when no packs were given: an activation names its root packs (ruling B3-4)
         */
        public Built build() {
            if (packs == null) {
                throw new IllegalStateException("An activation names its root packs (ruling B3-4, #704).");
            }
            Written written = new Written(writtenPacks, writtenSelected, writtenDeactivated, writtenProjectWide);
            return new Built(new ActivationDocument(this), violations, written);
        }
    }
}
