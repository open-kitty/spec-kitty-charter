package org.openkitty.charter.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.openkitty.charter.client.model.Artifact;
import org.openkitty.charter.client.model.RequirementKind;

/**
 * The generated client reads the answer of getEffectiveMissionType, the literal read of a mission type under an
 * activation, with its required {@code requirementKinds} (ADR-0092): the declared kinds in order, an empty list for a
 * type that declares none, and a coverage this client does not know as unknown, since the value set may widen while
 * the contract is 0.x. An answer without the member is refused, as the changelog's consumer note says. The templated
 * getEffectiveArtifact cannot decode this envelope (#796, open); this test reads the operation that answers it.
 */
class MissionTypeEnvelopeTest {

    private static final String ENVELOPE = """
            {"kind": "mission_type", "id": "software-dev", "packId": "core",
             "_links": {"self": {"href": "/api/v1/activations/a-1/artifacts/mission_type/software-dev"},
                        "collection": {"href": "/api/v1/activations/a-1/artifacts?kind=mission_type"},
                        "artifact": {"href": "/api/v1/packs/core/artifacts/mission_type/software-dev"}},
             "missionType": {"id": "software-dev", "schemaVersion": "1.0", "title": "Software Development",
                             "description": "Build software", "requiresSubstantiveSpec": true,
                             "expectedOutputArtifacts": []%s, "guards": [], "steps": [], "skeletons": []}}""";

    @Test
    void theDeclaredKindsDecodeInOrder() throws IOException {
        Artifact artifact = Artifact.fromJson(ENVELOPE.formatted(", \"requirementKinds\": ["
                + "{\"prefix\": \"FR\", \"term\": \"term:spec-kitty-core/functional-requirement\","
                + " \"coverage\": \"gated\"},"
                + "{\"prefix\": \"SC\", \"term\": \"core::term:spec-kitty-core/success-criterion\","
                + " \"coverage\": \"reported\"}]"));

        assertThat(artifact.getMissionType().getRequirementKinds())
                .extracting(RequirementKind::getPrefix, RequirementKind::getTerm, RequirementKind::getCoverage)
                .containsExactly(
                        tuple("FR", "term:spec-kitty-core/functional-requirement", RequirementKind.CoverageEnum.GATED),
                        tuple(
                                "SC",
                                "core::term:spec-kitty-core/success-criterion",
                                RequirementKind.CoverageEnum.REPORTED));
    }

    @Test
    void aTypeThatDeclaresNoKindDecodesToAnEmptyList() throws IOException {
        Artifact artifact = Artifact.fromJson(ENVELOPE.formatted(", \"requirementKinds\": []"));

        assertThat(artifact.getMissionType().getRequirementKinds()).isEmpty();
    }

    @Test
    void aCoverageThisClientDoesNotKnowDecodesToUnknown() throws IOException {
        Artifact artifact = Artifact.fromJson(ENVELOPE.formatted(", \"requirementKinds\": ["
                + "{\"prefix\": \"QR\", \"term\": \"term:research/question\", \"coverage\": \"sampled\"}]"));

        assertThat(artifact.getMissionType().getRequirementKinds().getFirst().getCoverage())
                .isEqualTo(RequirementKind.CoverageEnum.UNKNOWN_DEFAULT_OPEN_API);
    }

    @Test
    void anAnswerWithoutTheMemberIsRefused() {
        assertThatThrownBy(() -> Artifact.fromJson(ENVELOPE.formatted("")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("requirementKinds");
    }
}
