package ai.speckitty.charter.kernel.domain;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** A named refusal. The charter fails loud: never an empty success in place of one of these. */
public final class CharterRefusal extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** What is refused; part of the serialized form. */
    private final RefusalCode code;

    /** The packs the refusal names, the violating pack first; empty for a refusal about no particular pack. */
    private final transient List<RefusalPack> packs;

    /** The parts of the request body refused; empty but for a {@code 422 activation_invalid} (ADR-0020 D10). */
    private final transient List<RefusalViolation> violations;

    /** The packs that require or lock the artifact; empty but for a {@code 409 artifact_required}/{@code _locked}. */
    private final transient List<RequiringPack> requiredBy;

    /** The packs a composition needs and no configured pack declares; empty but for a refusal of the composition. */
    private final transient List<PackUlid> missingPacks;

    /**
     * Whether the request proposed what is refused: an activation write that changes the packs it builds on, whose
     * composition then refuses (#722). The transport answers such a refusal as the request's fault, not the packs'.
     */
    private final boolean proposedByTheRequest;

    /**
     * What a write that proposed the packs is refused with, when it differs ({@link #withProposed}); null otherwise.
     */
    private final transient @Nullable CharterRefusal proposed;

    /**
     * A refusal without an underlying cause.
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     */
    public CharterRefusal(RefusalCode code, String detail) {
        this(code, detail, List.of());
    }

    /**
     * A refusal that names the packs that broke the rule.
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param packs the packs the refusal names, the violating pack first
     */
    public CharterRefusal(RefusalCode code, String detail, List<RefusalPack> packs) {
        this(code, detail, packs, List.of(), List.of(), List.of());
    }

    private CharterRefusal(
            RefusalCode code,
            String detail,
            List<RefusalPack> packs,
            List<RefusalViolation> violations,
            List<RequiringPack> requiredBy,
            List<PackUlid> missingPacks) {
        super(detail);
        this.code = Objects.requireNonNull(code, "code");
        this.packs = List.copyOf(Objects.requireNonNull(packs, "packs"));
        this.violations = List.copyOf(Objects.requireNonNull(violations, "violations"));
        this.requiredBy = List.copyOf(Objects.requireNonNull(requiredBy, "requiredBy"));
        this.missingPacks = List.copyOf(Objects.requireNonNull(missingPacks, "missingPacks"));
        this.proposedByTheRequest = false;
        this.proposed = null;
    }

    /**
     * A copy of {@code content} with its marks set, keeping the cause, stack trace and suppressed exceptions of
     * {@code trail}.
     */
    private CharterRefusal(
            CharterRefusal content, CharterRefusal trail, boolean proposedMark, @Nullable CharterRefusal proposed) {
        super(content.getMessage());
        if (trail.getCause() != null) {
            initCause(trail.getCause());
        }
        this.code = content.code;
        this.packs = content.packs;
        this.violations = content.violations;
        this.requiredBy = content.requiredBy;
        this.missingPacks = content.missingPacks;
        this.proposedByTheRequest = proposedMark;
        this.proposed = proposed;
        setStackTrace(trail.getStackTrace());
        for (Throwable suppressed : trail.getSuppressed()) {
            addSuppressed(suppressed);
        }
    }

    /**
     * A refusal caused by another failure, for example a YAML parse error.
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param cause the failure that led to the refusal
     */
    public CharterRefusal(RefusalCode code, String detail, Throwable cause) {
        super(detail, cause);
        this.code = Objects.requireNonNull(code, "code");
        this.packs = List.of();
        this.violations = List.of();
        this.requiredBy = List.of();
        this.missingPacks = List.of();
        this.proposedByTheRequest = false;
        this.proposed = null;
    }

    /**
     * A refusal that names the parts of the request body it refuses, as a {@code 422 activation_invalid} does
     * (ADR-0020 D10).
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param violations the refused parts of the request body
     * @return the refusal
     */
    public static CharterRefusal withViolations(RefusalCode code, String detail, List<RefusalViolation> violations) {
        return new CharterRefusal(code, detail, List.of(), violations, List.of(), List.of());
    }

    /**
     * A refusal that names both the packs involved and the parts of the request it refuses, as a
     * {@code 409 artifact_referenced} does: the referring packs, and every referring artifact.
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param packs the packs the refusal names, the violating pack first
     * @param violations the refused parts
     * @return the refusal
     */
    public static CharterRefusal withPacksAndViolations(
            RefusalCode code, String detail, List<RefusalPack> packs, List<RefusalViolation> violations) {
        return new CharterRefusal(code, detail, packs, violations, List.of(), List.of());
    }

    /**
     * A refusal that names the packs requiring or locking an artifact, as a {@code 409 artifact_required} or
     * {@code artifact_locked} does (ADR-0020 D10).
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param requiredBy the packs that require or lock the artifact
     * @return the refusal
     */
    public static CharterRefusal withRequiredBy(RefusalCode code, String detail, List<RequiringPack> requiredBy) {
        return new CharterRefusal(code, detail, List.of(), List.of(), requiredBy, List.of());
    }

    /**
     * A refusal with every part a refusal can name: the closure checks' one refusal of a write (#556), which may name
     * packs, violations and the packs whose floor requires what it refuses, all at once.
     *
     * @param code the refusal code
     * @param detail what the caller needs to read
     * @param packs the packs it names
     * @param violations its violations
     * @param requiredBy the packs whose floor requires what it refuses
     * @param missingPacks the packs a composition needs and no configured pack declares
     * @return the refusal
     */
    public static CharterRefusal of(
            RefusalCode code,
            String detail,
            List<RefusalPack> packs,
            List<RefusalViolation> violations,
            List<RequiringPack> requiredBy,
            List<PackUlid> missingPacks) {
        return new CharterRefusal(code, detail, packs, violations, requiredBy, missingPacks);
    }

    /**
     * This refusal, naming the pack it is about, for a caller that knows the pack where the refusal's origin did not.
     *
     * @param pack the pack
     * @return the same refusal, naming the pack; this one when it names packs already
     */
    public CharterRefusal naming(RefusalPack pack) {
        return packs.isEmpty()
                ? new CharterRefusal(
                        of(code, String.valueOf(getMessage()), List.of(pack), violations, requiredBy, missingPacks),
                        this,
                        proposedByTheRequest,
                        proposed)
                : this;
    }

    /**
     * This refusal, marked as proposed by the request (#722): what is refused is what the request asked for, such as an
     * activation write that names packs which do not compose, so the request is at fault, not the configured packs.
     *
     * @return the same refusal, marked; this one when it is marked already
     */
    public CharterRefusal proposedByTheRequest() {
        return proposedByTheRequest ? this : new CharterRefusal(this, this, true, proposed);
    }

    /**
     * Whether the request proposed what is refused ({@link #proposedByTheRequest()}).
     *
     * @return true when the request is at fault for the refusal
     */
    public boolean isProposedByTheRequest() {
        return proposedByTheRequest;
    }

    /**
     * This refusal, carrying what a write that proposed the packs is refused with: a registration's mapping of the same
     * faults, where a fault the composition judges in what a pack wrote is {@code validation_failed}, no pack being
     * unreadable. A composing read answers this refusal as it is.
     *
     * @param asProposed the refusal of the mapped faults
     * @return the same refusal, carrying it
     */
    public CharterRefusal withProposed(CharterRefusal asProposed) {
        return new CharterRefusal(this, this, proposedByTheRequest, Objects.requireNonNull(asProposed, "asProposed"));
    }

    /**
     * The refusal as a write that proposed the packs answers it ({@link #withProposed}), with this refusal's cause,
     * stack trace and suppressed exceptions; this one when it carries none.
     *
     * @return the refusal the write answers
     */
    public CharterRefusal asProposed() {
        return proposed == null ? this : new CharterRefusal(proposed, this, proposedByTheRequest, null);
    }

    /**
     * The code of the refusal.
     *
     * @return what is refused
     */
    public RefusalCode code() {
        return code;
    }

    /**
     * The packs the refusal names, the violating pack first.
     *
     * @return the packs; empty when the refusal is about no particular pack
     */
    public List<RefusalPack> packs() {
        return packs;
    }

    /**
     * The parts of the request body the refusal names.
     *
     * @return the violations, unmodifiable; empty when the refusal names none
     */
    public List<RefusalViolation> violations() {
        return violations;
    }

    /**
     * The packs that require or lock the artifact the refusal is about.
     *
     * @return the requiring packs, unmodifiable; empty when the refusal names none
     */
    public List<RequiringPack> requiredBy() {
        return requiredBy;
    }

    /**
     * The packs a composition needs and no configured pack declares, by the {@code pack_id} an edge names.
     *
     * @return the missing packs, unmodifiable; empty when the refusal names none
     */
    public List<PackUlid> missingPacks() {
        return missingPacks;
    }
}
