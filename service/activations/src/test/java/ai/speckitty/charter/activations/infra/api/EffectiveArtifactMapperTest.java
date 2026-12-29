package ai.speckitty.charter.activations.infra.api;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.application.EffectiveArtifactAnswer;
import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.ArtifactNodeFacts;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.EffectiveSet.EffectiveArtifact;
import ai.speckitty.charter.activations.domain.EffectiveSet.Policy;
import ai.speckitty.charter.activations.domain.EffectiveSet.Reason;
import ai.speckitty.charter.activations.domain.EffectiveSet.State;
import ai.speckitty.charter.activations.domain.EffectiveSet.Suggestion;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.StoredActivation;
import ai.speckitty.charter.activations.infra.storage.InMemoryActivationRepository;
import ai.speckitty.charter.api.model.EffectiveArtifactRead;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The wire form of the read of one artifact: the facts of the winner, and links that follow the effective reads' style. */
class EffectiveArtifactMapperTest {

    private static final ActivationId ID = new ActivationId("a-1");
    private final EffectiveArtifactMapper mapper = new EffectiveArtifactMapper(new ActivationMapper("/api/v1/"));
    private final StoredActivation stored = new InMemoryActivationRepository()
            .create(
                    ID,
                    ActivationDocument.builder()
                            .packs(List.of(PackRef.of(new PackIdentifier("alpha"))))
                            .build()
                            .document())
            .orElseThrow();

    private EffectiveArtifactAnswer answer(EffectiveArtifact winner) {
        return answer(winner, ArtifactNodeFacts.NONE);
    }

    private EffectiveArtifactAnswer answer(EffectiveArtifact winner, ArtifactNodeFacts node) {
        CharterArtifact entity = new CharterArtifact() {
            @Override
            public ArtifactKind kind() {
                return winner.kind();
            }

            @Override
            public PackIdentifier packId() {
                return new PackIdentifier(winner.packId());
            }

            @Override
            public String localId() {
                return winner.artifactId();
            }

            @Override
            public Optional<String> schemaVersion() {
                return Optional.empty();
            }

            @Override
            public String label() {
                return winner.artifactId();
            }

            @Override
            public Optional<String> description() {
                return Optional.empty();
            }
        };
        return new EffectiveArtifactAnswer(
                stored,
                "sha256:source",
                "sha256:closure",
                winner,
                entity,
                Optional.empty(),
                node,
                Optional.empty(),
                Map.of());
    }

    private static EffectiveArtifact winner(
            ArtifactKind kind, String id, String pack, List<ArtifactRef> satisfiedBy, Optional<Suggestion> hint) {
        return new EffectiveArtifact(
                new ArtifactRef(kind, id),
                pack,
                State.INACTIVE,
                true,
                satisfiedBy,
                List.of(),
                Policy.LOCKED,
                Reason.OVERRIDDEN,
                hint,
                Optional.empty());
    }

    @Test
    void everyFactOfTheWinnerIsCopiedAndTheFingerprintsAreTheAnswers() {
        EffectiveArtifactRead wire = mapper.toRead(
                answer(winner(ArtifactKind.TACTIC, "t", "proj", List.of(), Optional.empty())), EnvironmentLens.NONE);

        assertThat(wire.getActivationId()).isEqualTo("a-1");
        assertThat(wire.getRevision()).isEqualTo(stored.revision().token());
        assertThat(wire.getGovernanceFingerprint()).isEqualTo("sha256:closure");
        assertThat(wire.getKind()).isEqualTo(EffectiveArtifactRead.KindEnum.TACTIC);
        assertThat(wire.getArtifactId()).isEqualTo("t");
        assertThat(wire.getPackId()).isEqualTo("proj");
        assertThat(wire.getState()).isEqualTo(EffectiveArtifactRead.StateEnum.INACTIVE);
        assertThat(wire.getRequired()).isTrue();
        assertThat(wire.getPolicy()).isEqualTo(EffectiveArtifactRead.PolicyEnum.LOCKED);
        assertThat(wire.getReason()).isEqualTo(EffectiveArtifactRead.ReasonEnum.OVERRIDDEN);
        assertThat(wire.getSatisfiedBy()).isNull();
        assertThat(wire.getSuggestion()).isNull();
    }

    @Test
    void theSatisfierAndTheSuggestionAreCarriedWhenTheWinnerHasThem() {
        EffectiveArtifactRead wire = mapper.toRead(
                answer(winner(
                        ArtifactKind.DIRECTIVE,
                        "D",
                        "main",
                        List.of(
                                new ArtifactRef(ArtifactKind.TACTIC, "F"),
                                new ArtifactRef(ArtifactKind.DIRECTIVE, "E")),
                        Optional.of(new Suggestion(Optional.of("when"), Optional.empty())))),
                EnvironmentLens.NONE);

        assertThat(wire.getSatisfiedBy())
                .as("every overrider, in the resolution's order (#439)")
                .extracting(reference -> reference.getKind().getValue() + ":" + reference.getArtifactId())
                .containsExactly("tactic:F", "directive:E");
        assertThat(wire.getSuggestion().getWhen()).isEqualTo("when");
        assertThat(wire.getSuggestion().getReason()).isNull();

        EffectiveArtifactRead both = mapper.toRead(
                answer(winner(
                        ArtifactKind.DIRECTIVE,
                        "D",
                        "main",
                        List.of(),
                        Optional.of(new Suggestion(Optional.empty(), Optional.of("why"))))),
                EnvironmentLens.NONE);
        assertThat(both.getSuggestion().getWhen()).isNull();
        assertThat(both.getSuggestion().getReason()).isEqualTo("why");
    }

    @Test
    void theLinksAreTheRequestTheKindsOwnReadTheWinnersPackReadItsReferencesAndTheActivation() {
        EffectiveArtifactRead wire = mapper.toRead(
                answer(winner(ArtifactKind.AGENT_PROFILE, "java jenny", "my pack", List.of(), Optional.empty())),
                EnvironmentLens.NONE);

        assertThat(wire.getLinks().keySet())
                .containsExactly("self", "effective-artifact", "artifact", "references", "up");
        assertThat(wire.getLinks().get("self").getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/agent_profile/java%20jenny/meta");
        assertThat(wire.getLinks().get("effective-artifact").getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/agent_profile/java%20jenny");
        assertThat(wire.getLinks().get("references").getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/agent_profile/java%20jenny/references");
        assertThat(wire.getLinks().get("artifact").getHref())
                .as("the winner's pack, not the first pack of the activation")
                .isEqualTo("/api/v1/packs/my%20pack/artifacts/agent_profile/java%20jenny");
        assertThat(wire.getLinks().get("up").getHref()).isEqualTo("/api/v1/activations/a-1");
    }

    @Test
    void theWinnersNodeIsServedAndLeftOutWhenItDeclaresNothing() {
        EffectiveArtifact winner = winner(ArtifactKind.TACTIC, "t", "proj", List.of(), Optional.empty());
        ArtifactNodeFacts declared = new ArtifactNodeFacts(Optional.of("interview#3"), List.of("confirmed"));
        ai.speckitty.charter.api.model.ArtifactNode expected = new ai.speckitty.charter.api.model.ArtifactNode()
                .provenance("interview#3")
                .tags(List.of("confirmed"));

        EffectiveArtifactRead served = mapper.toRead(answer(winner, declared), EnvironmentLens.NONE);
        EffectiveArtifactRead plain = mapper.toRead(answer(winner), EnvironmentLens.NONE);
        EffectiveArtifactRead tagsOnly = mapper.toRead(
                answer(winner, new ArtifactNodeFacts(Optional.empty(), List.of("confirmed"))), EnvironmentLens.NONE);
        EffectiveArtifactRead provenanceOnly = mapper.toRead(
                answer(winner, new ArtifactNodeFacts(Optional.of("interview#3"), List.of())), EnvironmentLens.NONE);

        assertThat(served.getNode()).isEqualTo(expected);
        assertThat(plain.getNode()).isNull();
        assertThat(tagsOnly.getNode().getProvenance()).isNull();
        assertThat(tagsOnly.getNode().getTags()).containsExactly("confirmed");
        assertThat(provenanceOnly.getNode().getProvenance()).isEqualTo("interview#3");
        assertThat(provenanceOnly.getNode().getTags())
                .as("an empty tags is never sent")
                .isNull();
    }

    @Test
    void aKindWithNoEffectiveReadOfItsOwnHasNoLinkToOne() {
        EffectiveArtifactRead wire = mapper.toRead(
                answer(winner(ArtifactKind.TACTIC, "t", "proj", List.of(), Optional.empty())), EnvironmentLens.NONE);

        assertThat(wire.getLinks().keySet()).containsExactly("self", "artifact", "references", "up");
    }

    @Test
    void theSelfLinkRepeatsTheEnvironmentTheRequestStated() {
        EffectiveArtifact winner = winner(ArtifactKind.DIRECTIVE, "D", "main", List.of(), Optional.empty());
        EnvironmentLens lens = EnvironmentLens.of(List.of("language:java"), Set.of());

        assertThat(mapper.toRead(answer(winner), lens).getLinks().get("self").getHref())
                .isEqualTo("/api/v1/activations/a-1/artifacts/directive/D/meta?env=language:java");
    }
}
