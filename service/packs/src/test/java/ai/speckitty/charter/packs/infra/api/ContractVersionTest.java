package ai.speckitty.charter.packs.infra.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ContractVersionTest {

    /**
     * Read from the bundled schemas: a const and a one-literal pattern are both pinned versions, an integer const is
     * its decimal text, and a schema that admits any semantic version (charter.yaml's) or declares none is absent.
     */
    @Test
    void theBuildWritesTheSchemaVersionEachPackSchemaPins() {
        assertThat(ContractVersion.packSchemas())
                .containsEntry("pack-descriptor", "2.0")
                .containsEntry("directive", "1.0")
                .containsEntry("policy", "1")
                .doesNotContainKey("charter")
                .doesNotContainKey("agent-profile");
    }
}
