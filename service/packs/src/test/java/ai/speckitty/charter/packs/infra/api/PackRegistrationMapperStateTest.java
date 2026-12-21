package ai.speckitty.charter.packs.infra.api;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.api.model.PackRegistration;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.packs.application.PackRegistrationService.Outcome;
import ai.speckitty.charter.packs.application.PackRegistrationService.RegistrationOutcome;
import ai.speckitty.charter.packs.application.PackRegistrationService.Replaced;
import ai.speckitty.charter.packs.application.PackRegistrations;
import ai.speckitty.charter.packs.application.PackRevision;
import ai.speckitty.charter.packs.application.RegistrationState;
import ai.speckitty.charter.packs.domain.ImpactCheck;
import ai.speckitty.charter.web.RefusalHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The registration state a registration's result answers (ADR-0093): a created or replaced pack, a dry run's included,
 * is the content its registration recorded; an unchanged one answers the state the history gives the content the job
 * found stored, which can be modified (a modified pack sent again) or unrecorded (a pack placed as files sent again).
 * A replaced one also reports the version, revision and state of the pack it replaced, so a restore over a modified pack
 * says that it discarded the changes at that revision (ruling (b) of 2026-12-21).
 */
class PackRegistrationMapperStateTest {

    private static final PackIdentifier ACME = new PackIdentifier("acme");
    private static final PackRevision STORED = PackRevision.compute(List.of("stored"));
    private static final PackRevision REGISTERED = PackRevision.compute(List.of("registered"));
    private static final PackRevision DISCARDED = PackRevision.compute(List.of("discarded"));

    /** What the port was asked: the pack, the version and the revision, as text. */
    private final List<String> asked = new ArrayList<>();

    private PackRegistrationMapper mapperAnswering(RegistrationState state) {
        PackRegistrations port = new PackRegistrations() {
            @Override
            public RegistrationState registration(PackIdentifier pack, String packVersion) {
                throw new AssertionError("a result is judged on its own revision, not on a read of the pack");
            }

            @Override
            public RegistrationState registration(PackIdentifier pack, String packVersion, PackRevision revision) {
                asked.add(pack.value() + "@" + packVersion + "@" + revision.token());
                return state;
            }
        };
        return new PackRegistrationMapper(new Hypermedia("/api/v1"), new RefusalHandler(), port);
    }

    private static RegistrationOutcome outcome(Outcome outcome, boolean dryRun) {
        return outcome(outcome, dryRun, RegistrationState.State.REGISTERED);
    }

    private static RegistrationOutcome outcome(Outcome outcome, boolean dryRun, RegistrationState.State replacedState) {
        return new RegistrationOutcome(
                outcome,
                ACME,
                new PackDescriptor(
                        "01M4P01D5TWB5FKZGNNQG3943P",
                        "1.1.0",
                        Optional.empty(),
                        "acme",
                        Optional.of(PackLevel.ORG),
                        Optional.empty()),
                PackLevel.ORG,
                STORED,
                new ImpactCheck.Notices(List.of(), List.of(), List.of(), List.of()),
                List.of(),
                false,
                outcome == Outcome.REPLACED
                        ? Optional.of(new Replaced("1.0.0", DISCARDED, replacedState))
                        : Optional.empty(),
                dryRun);
    }

    @Test
    void anUnchangedResultOfAModifiedPackAnswersModifiedAtTheRegisteredRevision() {
        PackRegistration result = mapperAnswering(
                        new RegistrationState(RegistrationState.State.MODIFIED, Optional.of(REGISTERED)))
                .result(outcome(Outcome.UNCHANGED, false), Map.of());

        assertThat(result.getRegistrationState()).isEqualTo(PackRegistration.RegistrationStateEnum.MODIFIED);
        assertThat(result.getRegisteredRevision()).isEqualTo(REGISTERED.token());
        assertThat(asked)
                .as("judged on the job's revision at the stored version")
                .containsExactly("acme@1.1.0@" + STORED.token());
    }

    @Test
    void anUnchangedResultOfAPackPlacedAsFilesAnswersUnrecordedWithNoRegisteredRevision() {
        PackRegistration result =
                mapperAnswering(RegistrationState.unrecorded()).result(outcome(Outcome.UNCHANGED, true), Map.of());

        assertThat(result.getRegistrationState()).isEqualTo(PackRegistration.RegistrationStateEnum.UNRECORDED);
        assertThat(result.getRegisteredRevision()).isNull();
        assertThat(asked).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource({"CREATED, false", "CREATED, true", "REPLACED, false", "REPLACED, true"})
    void aCreatedOrReplacedResultIsRegisteredAtItsRevisionWithoutAskingTheHistory(Outcome stored, boolean dryRun) {
        PackRegistration result =
                mapperAnswering(RegistrationState.unrecorded()).result(outcome(stored, dryRun), Map.of());

        assertThat(result.getRegistrationState()).isEqualTo(PackRegistration.RegistrationStateEnum.REGISTERED);
        assertThat(result.getRegisteredRevision()).isEqualTo(STORED.token());
        assertThat(asked)
                .as("the registration recorded this content; the history is not read")
                .isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "MODIFIED, false, modified",
        "MODIFIED, true, modified",
        "REGISTERED, false, registered",
        "UNRECORDED, false, unrecorded"
    })
    void aReplacedResultReportsTheVersionRevisionAndStateOfThePackItReplaced(
            RegistrationState.State replacedState, boolean dryRun, String token) {
        PackRegistration result = mapperAnswering(RegistrationState.unrecorded())
                .result(outcome(Outcome.REPLACED, dryRun, replacedState), Map.of());

        assertThat(result.getPreviousVersion()).isEqualTo("1.0.0");
        assertThat(result.getPreviousRevision())
                .as("the revision the replace discarded, not the one it stored")
                .isEqualTo(DISCARDED.token());
        assertThat(result.getPreviousRegistrationState())
                .isEqualTo(PackRegistration.PreviousRegistrationStateEnum.fromValue(token));
    }

    @ParameterizedTest
    @CsvSource({"CREATED, false", "CREATED, true", "UNCHANGED, false"})
    void aCreatedOrUnchangedResultReportsNothingReplaced(Outcome outcome, boolean dryRun) {
        PackRegistration result =
                mapperAnswering(RegistrationState.unrecorded()).result(outcome(outcome, dryRun), Map.of());

        assertThat(result.getPreviousVersion()).isNull();
        assertThat(result.getPreviousRevision()).isNull();
        assertThat(result.getPreviousRegistrationState()).isNull();
    }
}
