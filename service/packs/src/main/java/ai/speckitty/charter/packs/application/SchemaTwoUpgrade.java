package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackUlid;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The refusal of a stored pack whose {@code pack.yaml} predates the descriptor's version 2.0 (ADR-0095, DC-12, design
 * §14.4): {@code pack_unreadable}, its violation at {@code /schema_version}, its detail naming the remedy. A closure
 * that holds the pack answers it until the pack's 2.0 release is registered, or, in a read-only location,
 * re-provisioned. There is no reader of the earlier shape: the refusal is the upgrade path's first half, and
 * registering over the pack (DC-24) its second.
 *
 * <p>The refusal names the pack ({@link CharterRefusal#packs()}) when the file's raw {@code pack_id} is a ULID, so the
 * impact check can tell a fault whose only cause is that pack's descriptor ({@link #isPreSchemaTwo}).
 */
public final class SchemaTwoUpgrade {

    /** Where the violation of a pre-2.0 descriptor is. */
    public static final String POINTER = "/schema_version";

    private SchemaTwoUpgrade() {}

    /**
     * The refusal of a pre-2.0 descriptor.
     *
     * @param pack the configured name of the pack
     * @param declared the {@code schema_version} the file declares as written; empty when it declares none
     * @param rawPackId the {@code pack_id} the file declares as written, if any
     * @param rawName the {@code name} the file declares as written, if any
     * @param readOnly whether the pack lies in a read-only location (ADR-0081), whose remedy is to re-provision it
     * @return the refusal, {@code pack_unreadable}
     */
    public static CharterRefusal refusal(
            String pack,
            Optional<String> declared,
            Optional<String> rawPackId,
            Optional<String> rawName,
            boolean readOnly) {
        Objects.requireNonNull(pack, "pack");
        String detail = "pack.yaml of " + pack + " declares schema_version " + declared.orElse("none")
                + "; this service reads " + PackDescriptor.SCHEMA_VERSION + " (ADR-0095). "
                + (readOnly
                        ? "The pack lies in a read-only location: re-provision the location with the pack's"
                                + " schema_version " + PackDescriptor.SCHEMA_VERSION + " release, outside the service."
                        : "Register this pack's schema_version " + PackDescriptor.SCHEMA_VERSION
                                + " release, at a newer pack_version, or remove the pack.");
        List<RefusalPack> packs = rawPackId
                .filter(PackUlid::isUlid)
                .filter(ulid -> PackIdentifier.isPackId(pack))
                .map(ulid ->
                        List.of(new RefusalPack(new PackUlid(ulid), new PackIdentifier(pack), rawName.orElse(pack))))
                .orElse(List.of());
        return CharterRefusal.withPacksAndViolations(
                RefusalCode.PACK_UNREADABLE,
                detail,
                packs,
                List.of(new RefusalViolation(POINTER, RefusalCode.PACK_UNREADABLE.token(), detail)));
    }

    /**
     * Whether a refusal is caused only by pre-2.0 descriptors: {@code pack_unreadable} whose every violation is at
     * {@link #POINTER}.
     *
     * @param refused the refusal
     * @return {@code true} for the refusal of one or more pre-2.0 descriptors
     */
    public static boolean isPreSchemaTwo(CharterRefusal refused) {
        return refused.code() == RefusalCode.PACK_UNREADABLE
                && !refused.violations().isEmpty()
                && refused.violations().stream().allMatch(violation -> POINTER.equals(violation.pointer()));
    }
}
