package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.EventViolations;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * The event registries of a closure (ADR-0051 decisions 6 and 7): a namespace is claimed by exactly one registry, and
 * two namespaces that are equal or nested on a dot boundary overlap. Two registries of the closure, of one pack or of two,
 * that claim overlapping namespaces are refused, naming both. One registry may list a namespace and one nested in it;
 * its own identifiers are unique by the registry's own rule. Judged on every closure the composition judges: a
 * registration's, and an activation's.
 */
public final class EventRegistryCompose {

    /** The phase's rule name. */
    public static final String RULE = "event_registries";

    /**
     * The violation of two registries of one compose that claim overlapping namespaces (ADR-0051 decisions 6 and 7),
     * carried by the composition's {@code pack_unreadable} at the later registry's file, as the facet catalogue's codes
     * are.
     */
    public static final String NAMESPACE_OVERLAP = EventViolations.NAMESPACE_OVERLAP;

    /**
     * The violation of an {@code emit} that names no entry of a registry in the writer's {@code depends_on} closure, or a
     * joined identifier that names more than one (ADR-0051 decision 9; Operator, 25 December 2026), carried by the
     * composition's {@code pack_unreadable} at the lifecycle's file.
     */
    public static final String UNRESOLVED = EventViolations.UNRESOLVED;

    private EventRegistryCompose() {}

    /**
     * One member's registries against every registry ordered before them in the closure: each pair of overlapping
     * registries is reported once, at the later one, in closure order and then file order.
     *
     * @param closure the composed closure, the member among it
     * @param member the pack whose registries are judged
     * @param factsOf each member's composition facts
     * @return one fault per overlap, at the member's registry file; empty when none overlaps
     */
    public static List<ClosureFault> faultsOf(
            List<PackUnderResolution> closure,
            PackUnderResolution member,
            Function<PackUnderResolution, PackCompositionFacts> factsOf) {
        Objects.requireNonNull(closure, "closure");
        Objects.requireNonNull(member, "member");
        Objects.requireNonNull(factsOf, "factsOf");
        EventFacts ownFacts = factsOf.apply(member).lifecycles().events();
        Map<String, EventFacts.Registry> own = ownFacts.registries();
        List<ClosureFault> faults = new ArrayList<>(emitFaults(closure, member, ownFacts, factsOf));
        if (own.isEmpty()) {
            return List.copyOf(faults);
        }
        int at = closure.indexOf(member);
        List<Map.Entry<String, EventFacts.Registry>> ownEntries = List.copyOf(own.entrySet());
        for (int i = 0; i < ownEntries.size(); i++) {
            String id = ownEntries.get(i).getKey();
            EventFacts.Registry registry = ownEntries.get(i).getValue();
            String where =
                    "registry '" + id + "' of pack `" + member.descriptor().name() + "`";
            // The member's own registries before this one, then every registry of a pack ordered before the member.
            for (Map.Entry<String, EventFacts.Registry> earlier : ownEntries.subList(0, i)) {
                overlap(registry, earlier.getValue())
                        .ifPresent(pair -> faults.add(fault(
                                member,
                                member,
                                registry.file(),
                                where,
                                pair,
                                "registry '" + earlier.getKey() + "' of the same pack")));
            }
            for (PackUnderResolution earlierPack : closure.subList(0, Math.max(0, at))) {
                for (Map.Entry<String, EventFacts.Registry> other : factsOf.apply(earlierPack)
                        .lifecycles()
                        .events()
                        .registries()
                        .entrySet()) {
                    overlap(registry, other.getValue())
                            .ifPresent(pair -> faults.add(fault(
                                    member,
                                    earlierPack,
                                    registry.file(),
                                    where,
                                    pair,
                                    "registry '" + other.getKey() + "' of pack `"
                                            + earlierPack.descriptor().name() + "`")));
                }
            }
        }
        return List.copyOf(faults);
    }

    /**
     * The member's emits, each resolved against the registries of the member's {@code depends_on} closure, its own
     * included: exactly one entry must match.
     */
    private static List<ClosureFault> emitFaults(
            List<PackUnderResolution> closure,
            PackUnderResolution member,
            EventFacts ownFacts,
            Function<PackUnderResolution, PackCompositionFacts> factsOf) {
        if (ownFacts.emits().isEmpty()) {
            return List.of();
        }
        Map<String, PackUnderResolution> byId = new java.util.HashMap<>();
        closure.forEach(pack -> byId.putIfAbsent(pack.descriptor().packId(), pack));
        java.util.Set<String> reached = PackGraph.dependsOnClosure(
                member.descriptor().packId(), PackCompositionResolver.descriptorLookup(byId));
        List<EventType> entries = new ArrayList<>();
        for (PackUnderResolution pack : closure) {
            if (pack.equals(member) || reached.contains(pack.descriptor().packId())) {
                factsOf.apply(pack)
                        .lifecycles()
                        .events()
                        .registries()
                        .values()
                        .forEach(registry -> entries.addAll(registry.entries()));
            }
        }
        List<ClosureFault> faults = new ArrayList<>();
        for (EventFacts.OwnedEmits owned : ownFacts.emits()) {
            for (EventFacts.Emit emit : owned.emits()) {
                long matches = entries.stream()
                        .filter(entry -> entry.namedBy(emit.namespace(), emit.type()))
                        .count();
                if (matches == 1) {
                    continue;
                }
                // More than one match is defensive: overlap and in-registry uniqueness make it unreachable.
                String detail = emit.where() + " emits " + emit.spelling()
                        + (matches == 0
                                ? ", which no event registry of pack `"
                                        + member.descriptor().name() + "` or its depends_on closure lists"
                                : ", which names " + matches + " entries of the registries in force")
                        + " (ADR-0051 decision 9)";
                faults.add(ClosureFault.of(
                        PackOrigins.of(member.configured().id()),
                        RULE,
                        RefusalCode.PACK_UNREADABLE,
                        "pack `" + member.descriptor().name() + "`: " + detail,
                        List.of(refusalPack(member)),
                        List.of(new RefusalViolation(owned.file(), UNRESOLVED, detail))));
            }
        }
        return faults;
    }

    /** The first pair of overlapping namespaces of two registries, this one's first. */
    private static java.util.Optional<String[]> overlap(EventFacts.Registry one, EventFacts.Registry other) {
        for (String namespace : one.namespaces()) {
            for (String claimed : other.namespaces()) {
                if (EventFacts.overlap(namespace, claimed)) {
                    return java.util.Optional.of(new String[] {namespace, claimed});
                }
            }
        }
        return java.util.Optional.empty();
    }

    private static ClosureFault fault(
            PackUnderResolution member,
            PackUnderResolution holder,
            String file,
            String where,
            String[] pair,
            String other) {
        String detail = where + " claims the namespace " + pair[0] + ", which overlaps " + pair[1] + " that " + other
                + " claims: a namespace is claimed by one registry in a compose (ADR-0051 decisions 6 and 7)";
        List<RefusalPack> named = holder.equals(member)
                ? List.of(refusalPack(member))
                : List.of(refusalPack(member), refusalPack(holder));
        return ClosureFault.of(
                PackOrigins.of(member.configured().id()),
                RULE,
                RefusalCode.PACK_UNREADABLE,
                detail,
                named,
                List.of(new RefusalViolation(file, NAMESPACE_OVERLAP, detail)));
    }

    private static RefusalPack refusalPack(PackUnderResolution pack) {
        return new RefusalPack(
                pack.descriptorId(), pack.configured().id(), pack.descriptor().name());
    }
}
