package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.PackDescriptorRepository;
import ai.speckitty.charter.packs.domain.PackDocumentRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The summary read of a stored pack: what it refuses to summarise is a 404, not a 500 and not an empty summary; what it
 * summarises carries its registration state, judged on the revision the read computed.
 */
class PackSummaryQueryTest {

    private final PackDescriptorRepository descriptors = mock(PackDescriptorRepository.class);
    private final PackRevisions revisions = mock(PackRevisions.class);
    private final PackRegistrations registrations = mock(PackRegistrations.class);
    private final PackSummaryQuery query = new PackSummaryQuery(
            new ConsistentRead(() -> "sha256:" + "0".repeat(64)),
            () -> List.of(
                    new ConfiguredPack(new PackIdentifier("built-in-pack"), PackLevel.BUILT_IN),
                    new ConfiguredPack(new PackIdentifier("acme"), PackLevel.ORG)),
            descriptors,
            revisions,
            mock(PackDocumentRepository.class),
            registrations);

    @Test
    void aPackThatDeclaresTheBuiltInLevelIsSummarisedAsEveryPackIs() {
        // ADR-0094: the level decides no read; a foundation pack is read as any pack, unrecorded until registered.
        PackIdentifier builtIn = new PackIdentifier("built-in-pack");
        PackRevision revision = PackRevision.compute(List.of("placed"));
        PackDescriptor descriptor = mock(PackDescriptor.class);
        when(descriptor.packVersion()).thenReturn("1.0.0");
        when(descriptors.get(builtIn)).thenReturn(descriptor);
        when(revisions.currentRevision(builtIn)).thenReturn(revision);
        RegistrationState unrecorded = new RegistrationState(RegistrationState.State.UNRECORDED, Optional.empty());
        when(registrations.registration(builtIn, "1.0.0", revision)).thenReturn(unrecorded);

        PackSummaryQuery.Summary summary = query.summary("built-in-pack").value();

        assertThat(summary.pack()).isEqualTo(builtIn);
        assertThat(summary.descriptor()).isSameAs(descriptor);
        assertThat(summary.revision()).isEqualTo(revision);
        assertThat(summary.registration()).isEqualTo(unrecorded);
    }

    @Test
    void anUnknownPackIsNotFoundAndNoRevisionIsComputed() {
        assertThatThrownBy(() -> query.summary("nobody"))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_NOT_FOUND));
        verifyNoInteractions(revisions);
    }

    @Test
    void aStoredPackIsSummarisedWithItsRegistrationStateJudgedOnTheRevisionTheReadComputed() {
        PackIdentifier acme = new PackIdentifier("acme");
        PackRevision edited = PackRevision.compute(List.of("edited"));
        PackRevision registered = PackRevision.compute(List.of("registered"));
        PackDescriptor descriptor = mock(PackDescriptor.class);
        when(descriptor.packVersion()).thenReturn("1.1.0");
        when(descriptors.get(acme)).thenReturn(descriptor);
        when(revisions.currentRevision(acme)).thenReturn(edited);
        RegistrationState modified = new RegistrationState(RegistrationState.State.MODIFIED, Optional.of(registered));
        when(registrations.registration(acme, "1.1.0", edited)).thenReturn(modified);

        PackSummaryQuery.Summary summary = query.summary("acme").value();

        assertThat(summary.revision()).isEqualTo(edited);
        assertThat(summary.registration()).isEqualTo(modified);
        verify(revisions, times(1)).currentRevision(acme);
    }
}
