package ai.speckitty.charter.packs.infra.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * The service version the build writes is the root project's {@code version}, a semantic version as the contract's
 * pattern asks, and the one version of both contracts (ADR-0103).
 */
class ServiceVersionTest {

    private static final String SEMVER = "(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(-[0-9A-Za-z.-]+)?";

    @Test
    void theBuildWritesTheProjectVersionAsASemanticVersion() {
        assertThat(ServiceVersion.value()).matches(SEMVER);
        assertThat(ServiceVersion.value()).isEqualTo(System.getProperty("charter.projectVersion"));
        assertThat(ServiceVersion.value()).isEqualTo(ContractVersion.value());
    }
}
