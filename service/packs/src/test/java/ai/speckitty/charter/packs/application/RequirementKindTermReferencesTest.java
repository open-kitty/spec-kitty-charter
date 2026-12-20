package ai.speckitty.charter.packs.application;

import static ai.speckitty.charter.packs.application.PackRegistrationServiceTest.refusal;
import static ai.speckitty.charter.packs.application.PackRegistrationServiceTest.ulid;
import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.application.PackRegistrationService.Outcome;
import ai.speckitty.charter.packs.application.PackRegistrationService.Preconditions;
import ai.speckitty.charter.packs.application.PackRegistrationService.RegistrationOutcome;
import ai.speckitty.charter.packs.application.PackRegistrationServiceTest.Packs;
import ai.speckitty.charter.packs.application.PackRegistrationServiceTest.Rig;
import ai.speckitty.charter.packs.domain.PackCompositionResolver;
import ai.speckitty.charter.packs.infra.storage.FileSystemPackSources;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A mission type's requirement-kind {@code term} over stored packs (ADR-0092 decisions 5 and 6; FR-006): the type
 * returns each term from {@code writtenReferences()}, so the compose's one reference check (ADR-0053 decision 7) judges
 * it as it judges a glossary term's {@code see_also}, with no checker of its own, and the type derives no
 * {@code vocabulary} relationship to it (ADR-0064 decision 11). Each refused case sits beside its control: a bare term
 * only another pack holds is refused unqualified, a qualified term its pack does not hold is refused missing, and a bare
 * term that no held context resolves is accepted, not refused, with no holder: the pack registers, the term stands
 * among the compose's references, and the holding answer ({@link PackCompositionResolver#holderOf}) finds no holder.
 * Nothing reports it: since the type mints no edge, the edge-based reads ({@link EdgeIndex#writtenLinks()}, the
 * references read) do not list it, as they do not list an agent profile's selection data.
 *
 * <p>A reference refusal carries no file and no member pointer; its detail names the pack and the reference.
 */
@DisplayName("a requirement kind's term is judged as a reference and mints no edge (ADR-0092)")
class RequirementKindTermReferencesTest {

    private static final String BASE_ID = ulid('C');
    private static final String DERIVED_ID = ulid('D');
    private static final String DEPENDS_ON_BASE = "depends_on:\n  - pack_id: " + BASE_ID + "\n    range: '>=1.0'\n";
    private static final PackIdentifier DERIVED = new PackIdentifier("derived");
    private static final Urn TYPE = Urn.parse("mission_type:rx").orElseThrow();

    /** A glossary context file holding the terms. */
    private static String glossary(String id, String... terms) {
        StringBuilder text = new StringBuilder("""
                schema_version: "1.0"
                id: %s
                name: %s
                description: d
                terms:
                """.formatted(id, id));
        for (String term : terms) {
            text.append("- id: ").append(term).append("\n  name: ").append(term);
            text.append("\n  definition: d\n  status: active\n");
        }
        return text.toString();
    }

    /** The mission type {@code rx}, its two steps linked from it, declaring one kind per term given. */
    private static String missionType(String... terms) {
        StringBuilder text = new StringBuilder("""
                schema_version: '1.0'
                id: rx
                title: Rx
                description: A mission type.
                requirement_kinds:
                """);
        for (int i = 0; i < terms.length; i++) {
            text.append("- prefix: K").append((char) ('A' + i)).append('\n');
            text.append("  term: '").append(terms[i]).append("'\n");
            text.append("  coverage: gated\n");
        }
        return text + """
                steps:
                - id: a
                  title: A
                - id: b
                  title: B
                """;
    }

    private static final String STEP_LINKS = """
            schema_version: '1.0'
            generated_at: STATIC
            nodes: []
            edges:
            - source: mission_type:rx
              target: action:rx/a
              relation: requires
            - source: mission_type:rx
              target: action:rx/b
              relation: requires
            """;

    /** The base pack: context g holds lane. */
    private static Packs base() {
        return Packs.of(BASE_ID, "base", "1.0.0", "org")
                .directive("A_ONE", "A")
                .file("glossaries/g.glossary.yaml", glossary("g", "lane"));
    }

    /** The derived pack: its own context k holds word, and its mission type declares kinds citing the terms. */
    private static Packs derived(String... terms) {
        return Packs.of(DERIVED_ID, "derived", "1.0.0", "project", DEPENDS_ON_BASE)
                .file("glossaries/k.glossary.yaml", glossary("k", "word"))
                .file("missions/rx/rx.mission-type.yaml", missionType(terms))
                .file("mission_type.graph.yaml", STEP_LINKS);
    }

    private static Rig rigWithBase(Path host) {
        Rig rig = new Rig(host);
        assertThat(rig.register("base", rig.stage(base()), Preconditions.none()).outcome())
                .isEqualTo(Outcome.CREATED);
        return rig;
    }

    private static RegistrationOutcome registerDerived(Rig rig, String... terms) {
        return rig.register("derived", rig.stage(derived(terms)), Preconditions.none());
    }

    private static OfferingReadService.ComposedClosure composed(Rig rig) {
        ConsistentRead read = new ConsistentRead(new FileSystemPackSources(rig.locations), rig.generation);
        return new OfferingReadService(rig.repository, rig.repository, rig.repository, read)
                .composedWithFacts(rig.repository.configured().stream()
                        .map(ai.speckitty.charter.packs.domain.ConfiguredPack::id)
                        .toList());
    }

    private static List<EdgeIndex.Link> writtenLinks(OfferingReadService.ComposedClosure closure) {
        return EdgeIndex.of(closure.packs(), closure.facts()).writtenLinks().stream()
                .filter(link -> link.source().equals(TYPE))
                .toList();
    }

    private static Optional<String> holder(OfferingReadService.ComposedClosure closure, String reference) {
        return PackCompositionResolver.holderOf(closure.packs(), DERIVED, PackQualifiedReference.parse(reference))
                .map(pack -> pack.configured().id().value());
    }

    @Test
    @DisplayName("a bare term its own pack's glossary holds registers, and resolves in that pack")
    void aBareTermOfItsOwnPackRegisters(@TempDir Path host) {
        Rig rig = rigWithBase(host);

        assertThat(registerDerived(rig, "term:k/word").outcome()).isEqualTo(Outcome.CREATED);
        assertThat(holder(composed(rig), "term:k/word")).contains("derived");
    }

    @Test
    @DisplayName("a bare term only another pack holds is refused unqualified, naming the term; qualified, it registers")
    void aBareTermOfAnotherPackIsRefusedUnqualified(@TempDir Path host) {
        Rig rig = rigWithBase(host);

        CharterRefusal refused = refusal(() -> registerDerived(rig, "term:k/word", "term:g/lane"));

        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_REFERENCE_UNQUALIFIED);
        assertThat(refused.getMessage())
                .contains("writes the bare reference `term:g/lane`")
                .contains("a cross-pack reference is written pack-qualified");
        assertThat(refused.violations())
                .as("a reference refusal carries no violation, so no pointer")
                .isEmpty();
        assertThat(registerDerived(rig, "term:k/word", "base::term:g/lane").outcome())
                .as("the control: the same term, pack-qualified")
                .isEqualTo(Outcome.CREATED);
        assertThat(holder(composed(rig), "base::term:g/lane")).contains("base");
    }

    @Test
    @DisplayName("a qualified term the named pack does not hold is refused missing; one it holds registers")
    void aQualifiedTermTheNamedPackLacksIsRefusedMissing(@TempDir Path host) {
        Rig rig = rigWithBase(host);

        CharterRefusal refused = refusal(() -> registerDerived(rig, "base::term:g/nope"));

        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING);
        assertThat(refused.getMessage())
                .contains("writes the reference `base::term:g/nope`")
                .contains("does not hold `term:g/nope`");
        assertThat(refused.violations())
                .as("a reference refusal carries no violation, so no pointer")
                .isEmpty();
        assertThat(registerDerived(rig, "base::term:g/lane").outcome())
                .as("the control: a qualified term the named pack holds")
                .isEqualTo(Outcome.CREATED);
    }

    @Test
    @DisplayName("a bare term that no held context resolves is accepted, not refused, with no holder")
    void aBareTermThatResolvesNowhereIsAcceptedNotRefusedWithNoHolder(@TempDir Path host) {
        Rig rig = rigWithBase(host);

        RegistrationOutcome outcome = registerDerived(rig, "term:k/word", "term:k/nope", "term:zz/lane");

        assertThat(outcome.outcome()).as("the pack registers").isEqualTo(Outcome.CREATED);
        assertThat(outcome.diagnostics())
                .as("the registration warns of nothing: no checker of its own judges the term")
                .isEmpty();
        OfferingReadService.ComposedClosure closure = composed(rig);
        assertThat(closure.facts().get("derived").references())
                .as("the compose's reference check reads the terms, broken ones included")
                .contains("term:k/word", "term:k/nope", "term:zz/lane");
        assertThat(holder(closure, "term:k/word")).as("the control resolves").contains("derived");
        assertThat(holder(closure, "term:k/nope")).as("k is held, nope is not").isEmpty();
        assertThat(holder(closure, "term:zz/lane")).as("no pack holds zz").isEmpty();
    }

    @Test
    @DisplayName("the type's terms are among the pack's compose references, and the type derives no vocabulary link")
    void theTermsAreReferencesAndMintNoEdge(@TempDir Path host) {
        Rig rig = rigWithBase(host);
        assertThat(registerDerived(rig, "term:k/word", "base::term:g/lane").outcome())
                .isEqualTo(Outcome.CREATED);

        OfferingReadService.ComposedClosure closure = composed(rig);

        assertThat(closure.facts().get("derived").references()).contains("term:k/word", "base::term:g/lane");
        assertThat(writtenLinks(closure))
                .as("the type's links are its requires edges to its steps, and nothing onto a term")
                .extracting(EdgeIndex.Link::relation)
                .containsOnly(RelationType.REQUIRES)
                .doesNotContain(RelationType.VOCABULARY);
        assertThat(writtenLinks(closure)).hasSize(2);
    }
}
