package ai.speckitty.charter.packs.application;

import java.util.Objects;

/**
 * The fingerprint of the inputs the service answers from (ADR-0011), and the worktree id its audit records name
 * (ADR-0065 D13), which no response carries.
 */
public final class ServiceInfoQuery {

    private final String worktree;
    private final ConsistentRead read;

    /**
     * A query whose answers {@code read} verifies, for a service whose audit records name {@code worktree}.
     *
     * @param worktree the opaque worktree id the audit records name
     * @param read the verifier that digests the inputs afresh for every answer
     */
    public ServiceInfoQuery(String worktree, ConsistentRead read) {
        this.worktree = Objects.requireNonNull(worktree, "worktree");
        this.read = Objects.requireNonNull(read, "read");
    }

    /**
     * The worktree id the audit records name, which needs no file read.
     *
     * @return the opaque worktree id, never a host path
     */
    public String worktree() {
        return worktree;
    }

    /**
     * The current source fingerprint, digested twice. The answer carries the digest both reads agree on.
     *
     * @return the service info
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when an input cannot be read
     *     by the first digest (not retryable), or with {@code STALE_INPUT} when the two digests differ or the second
     *     cannot be taken because an input changed while the info was read (retryable: read it again)
     */
    public ServiceInfo answer() {
        return read.readAt("The inputs changed while the service info was read; read it again.", ServiceInfo::new)
                .value();
    }
}
