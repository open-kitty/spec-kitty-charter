package ai.speckitty.charter.kernel.domain;

import java.util.Objects;

/**
 * One explicit {@code overrides} entry of a pack's {@code pack.yaml} (ADR-0095), in one of its three closed forms:
 * a {@link Replacement}, a {@link PresetReplacement} or a {@link Settlement}. Authored, never derived. Each names the
 * other pack by {@code pack_id} and the {@code pack_version} of that pack the entry was authored against (Q8), kept as
 * written. The record holds only what the file states: whether the named pack is in the closure, built on or a
 * contestant is the composition's business, not this value's.
 */
public sealed interface PackOverride {

    /**
     * The {@code pack_id} of the other pack the entry names: the replaced pack, or the settled member.
     *
     * @return the pack id
     */
    String named();

    /**
     * The {@code pack_version} of the named pack this entry was authored against, as written.
     *
     * @return the version label
     */
    String version();

    /**
     * A replacement: this pack's own copy of {@code artifact} wholly replaces the copy of {@code replaces}, a pack this
     * pack builds on over {@code depends_on} or {@code parent_pack}. For a mission type it covers the type's steps.
     *
     * @param artifact the artifact's reference, opaque here (C-005: no URN parsing or re-spelling)
     * @param replaces the {@code pack_id} of the pack whose copy this pack's copy replaces
     * @param version the {@code pack_version} of the replaced pack this entry was authored against
     */
    record Replacement(String artifact, String replaces, String version) implements PackOverride {

        /**
         * A replacement.
         *
         * @param artifact the replaced artifact
         * @param replaces the replaced pack id
         * @param version the authored-against version label
         */
        public Replacement {
            nonBlank(artifact, "artifact");
            nonBlank(replaces, "replaces");
            nonBlank(version, "version");
        }

        @Override
        public String named() {
            return replaces;
        }
    }

    /**
     * A preset replacement: the selection of this pack's copy of {@code preset} replaces the copy of {@code replaces},
     * a pack this pack builds on; the must-have items of both copies stay on the floor (ruling B, DC-7, DC-17).
     *
     * @param preset the preset's id
     * @param replaces the {@code pack_id} of the pack whose copy this pack's copy replaces
     * @param version the {@code pack_version} of the replaced pack this entry was authored against
     */
    record PresetReplacement(String preset, String replaces, String version) implements PackOverride {

        /**
         * A preset replacement.
         *
         * @param preset the replaced preset id
         * @param replaces the replaced pack id
         * @param version the authored-against version label
         */
        public PresetReplacement {
            nonBlank(preset, "preset");
            nonBlank(replaces, "replaces");
            nonBlank(version, "version");
        }

        @Override
        public String named() {
            return replaces;
        }
    }

    /**
     * A settlement: in a contest of holders of {@code artifact}, or of packs that change it, that none builds on all of,
     * the copy (or change) of {@code member} is in force. It counts only from a pack that builds on every contestant and
     * holds no copy.
     *
     * @param artifact the contested artifact's reference, for a step its mission type, opaque here (C-005)
     * @param member the {@code pack_id} of the contestant whose copy is in force
     * @param version the {@code pack_version} of the member this entry was authored against
     */
    record Settlement(String artifact, String member, String version) implements PackOverride {

        /**
         * A settlement.
         *
         * @param artifact the contested artifact
         * @param member the winning member pack id
         * @param version the authored-against version label
         */
        public Settlement {
            nonBlank(artifact, "artifact");
            nonBlank(member, "member");
            nonBlank(version, "version");
        }

        @Override
        public String named() {
            return member;
        }
    }

    private static void nonBlank(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
