package ai.speckitty.charter.kernel.domain.kinds;

/**
 * The {@link ai.speckitty.charter.kernel.domain.NodeKind#EVENT_REGISTRY} kind, as a type (ADR-0051). It is never
 * instantiated, and it is in no group: no relation admits a registry at either end.
 */
public final class EventRegistry implements Kind {

    private EventRegistry() {}
}
