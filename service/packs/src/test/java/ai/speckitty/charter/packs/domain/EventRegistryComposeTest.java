package ai.speckitty.charter.packs.domain;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName(
        "Event registries of a closure: no two overlap, and every emit resolves to one entry (ADR-0051 d6, d7, d9)")
class EventRegistryComposeTest {

    private static PackUnderResolution pack(String name, List<String> dependsOn) {
        PackDescriptor descriptor = new PackDescriptor(
                FixtureUlids.of(name),
                "1.0.0",
                Optional.empty(),
                name,
                Optional.empty(),
                Optional.empty(),
                PackPaths.none(),
                dependsOn.stream()
                        .map(other -> new PackDependency(FixtureUlids.of(other), ">=0"))
                        .toList());
        return new PackUnderResolution(new ConfiguredPack(new PackIdentifier(name)), descriptor, List.of(), List.of());
    }

    private static final PackUnderResolution EVENTS = pack("events", List.of());
    private static final PackUnderResolution FLOW = pack("flow", List.of("events"));
    private static final PackUnderResolution STRANGER = pack("stranger", List.of());

    private static EventFacts.Registry registry(String id, String namespace, String... types) {
        return new EventFacts.Registry(
                "event_registries/" + id + ".event-registry.yaml",
                List.of(namespace),
                java.util.Arrays.stream(types)
                        .map(type -> new EventFacts.Entry(namespace, type))
                        .toList());
    }

    private static PackCompositionFacts facts(EventFacts events) {
        PackCompositionFacts none = PackCompositionFacts.NONE;
        return new PackCompositionFacts(
                none.changed(),
                none.held(),
                none.declared(),
                none.references(),
                none.policy(),
                none.presets(),
                none.edges(),
                none.prompts(),
                none.terms(),
                none.delegations(),
                none.facets(),
                none.conditions(),
                none.enforcement(),
                new LifecycleFacts(
                        Map.of(),
                        Map.of(),
                        List.of(),
                        List.of(),
                        Map.of(),
                        ReferenceFacts.NONE.schemas(),
                        java.util.Set.of(),
                        LifecycleFacts.AssetFacts.NONE,
                        events));
    }

    private static final PackCompositionFacts EVENTS_FACTS =
            facts(new EventFacts(Map.of("review", registry("review", "com.acme.review", "requested.v1"))));

    private static List<ClosureFault> judge(
            List<PackUnderResolution> closure, PackUnderResolution member, PackCompositionFacts memberFacts) {
        return EventRegistryCompose.faultsOf(
                closure,
                member,
                pack -> pack.equals(member)
                        ? memberFacts
                        : pack.equals(EVENTS) ? EVENTS_FACTS : PackCompositionFacts.NONE);
    }

    private static PackCompositionFacts emitting(EventFacts.Emit... emits) {
        return facts(new EventFacts(
                Map.of(), List.of(new EventFacts.OwnedEmits("lifecycles/wp.lifecycle.yaml", List.of(emits)))));
    }

    private static EventFacts.Emit tuple(String namespace, String type) {
        return new EventFacts.Emit("lifecycle 'wp' transition a -> b", Optional.of(namespace), type);
    }

    private static EventFacts.Emit joined(String identifier) {
        return new EventFacts.Emit("lifecycle 'wp' transition a -> b", Optional.empty(), identifier);
    }

    @Test
    @DisplayName("an emit of a registry in depends_on resolves, written as the tuple or joined")
    void anEmitInTheClosureResolves() {
        List<PackUnderResolution> closure = List.of(EVENTS, FLOW);
        assertThat(judge(closure, FLOW, emitting(tuple("com.acme.review", "requested.v1"))))
                .isEmpty();
        assertThat(judge(closure, FLOW, emitting(joined("com.acme.review.requested.v1"))))
                .isEmpty();
    }

    @Test
    @DisplayName("an emit no registry of the closure lists, or of a registry outside depends_on, is event_unresolved")
    void anEmitThatDoesNotResolveIsRefused() {
        assertThat(judge(List.of(EVENTS, FLOW), FLOW, emitting(tuple("com.acme.review", "landed.v1"))))
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.reason().code().value()).isEqualTo(RefusalCode.PACK_UNREADABLE.token());
                    assertThat(fault.violations())
                            .extracting(RefusalViolation::code, RefusalViolation::pointer)
                            .containsExactly(org.assertj.core.groups.Tuple.tuple(
                                    EventRegistryCompose.UNRESOLVED, "lifecycles/wp.lifecycle.yaml"));
                });
        assertThat(judge(List.of(EVENTS, STRANGER), STRANGER, emitting(joined("com.acme.review.requested.v1"))))
                .as("the registry's pack is in the compose but outside the writer's depends_on")
                .singleElement()
                .satisfies(fault -> assertThat(fault.reason().detail()).contains("no event registry"));
    }

    @Test
    @DisplayName("a registry nested on a dot boundary in an earlier pack is event_namespace_overlap; a prefix is not")
    void overlappingRegistriesAreRefusedOnce() {
        List<PackUnderResolution> closure = List.of(EVENTS, FLOW);
        assertThat(judge(closure, FLOW, facts(new EventFacts(Map.of("acme", registry("acme", "com.acme", "x.v1"))))))
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.violations())
                            .extracting(RefusalViolation::code)
                            .containsExactly(EventRegistryCompose.NAMESPACE_OVERLAP);
                    assertThat(fault.reason().detail()).contains("com.acme", "com.acme.review", "events");
                });
        assertThat(judge(closure, EVENTS, EVENTS_FACTS))
                .as("the earlier pack of the pair reports nothing: each pair is reported once, at the later")
                .isEmpty();
        assertThat(judge(
                        closure, FLOW, facts(new EventFacts(Map.of("corp", registry("corp", "com.acmecorp", "x.v1"))))))
                .isEmpty();
        assertThat(EventFacts.overlap("com.acme", "com.acme")).isTrue();
        assertThat(EventFacts.overlap("com.acme", "com.acme.review")).isTrue();
        assertThat(EventFacts.overlap("com.acme", "com.acmecorp")).isFalse();
    }
}
