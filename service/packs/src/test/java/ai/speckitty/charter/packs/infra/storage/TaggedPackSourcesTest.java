package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.Fingerprint;
import org.junit.jupiter.api.Test;

/** What the source fingerprint digests: the domain tag and the packs' digest, nothing else. */
class TaggedPackSourcesTest {

    private static final String PACKS = "sha256:" + "ab".repeat(32);

    @Test
    void theDigestChangesWithThePacksDigest() {
        assertThat(new TaggedPackSources(() -> PACKS).fingerprint())
                .isNotEqualTo(new TaggedPackSources(() -> "sha256:" + "cd".repeat(32)).fingerprint());
    }

    @Test
    void theDigestHasTheDocumentedLayout() {
        assertThat(new TaggedPackSources(() -> PACKS).fingerprint())
                .isEqualTo(Fingerprint.sha256()
                        .add("charter-sources/v1")
                        .add(PACKS)
                        .value());
    }
}
