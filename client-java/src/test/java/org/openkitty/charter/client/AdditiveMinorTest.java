package org.openkitty.charter.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.openkitty.charter.client.model.OfferingPack;

/**
 * A client generated today reads what a later, additive 0.x minor may answer (#217): an enum value it does not know and
 * a member it does not know. The fuller forward-compatibility suite is #221's.
 */
class AdditiveMinorTest {

    private static final String PACK = """
            {"packId": "acme", "descriptorPackId": "acme", "name": "Acme", "version": "1.0.0",
             "dependsOn": [], "registrationState": "%s",
             "_links": {"artifacts": {"href": "/api/v1/packs/acme/artifacts"}}%s}""";

    @Test
    void aKnownAnswerDecodesAsDeclared() throws IOException {
        OfferingPack pack = OfferingPack.fromJson(PACK.formatted("registered", ""));

        assertThat(pack.getRegistrationState()).isEqualTo(OfferingPack.RegistrationStateEnum.REGISTERED);
        assertThat(pack.getAdditionalProperties()).isNullOrEmpty();
    }

    @Test
    void anEnumValueThisClientDoesNotKnowDecodesToUnknown() throws IOException {
        OfferingPack pack = OfferingPack.fromJson(PACK.formatted("galaxy", ""));

        assertThat(pack.getRegistrationState()).isEqualTo(OfferingPack.RegistrationStateEnum.UNKNOWN_DEFAULT_OPEN_API);
        assertThat(pack.getPackId()).isEqualTo("acme");
    }

    @Test
    void aMemberThisClientDoesNotKnowIsKeptAndTheKnownMembersDecode() throws IOException {
        OfferingPack pack = OfferingPack.fromJson(PACK.formatted("registered", ", \"addedLater\": \"x\""));

        assertThat(pack.getName()).isEqualTo("Acme");
        assertThat(pack.getLinks()).containsKey("artifacts");
        assertThat(pack.getAdditionalProperty("addedLater")).isEqualTo("x");
    }
}
