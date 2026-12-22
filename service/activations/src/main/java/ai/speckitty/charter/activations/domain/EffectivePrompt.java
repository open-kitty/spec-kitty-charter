package ai.speckitty.charter.activations.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The effective prompt of one step under an activation (FR-003, FR-005; ADR-0066 decisions 4, 5 and 9): the prompt in
 * force as it is stored, every slot it declares in declaration order, each with the fragments of the step enhancements
 * in force that fill it. The packs slice decides it; this is the activations slice's value of it, which the read answers and the tag never digests.
 *
 * <p>A step with no prompt companion has no prompt: no text, no pack and no slot ({@link #NONE}, squad A11). The
 * fragments of a slot are in the order the packs slice gives them (the enhancing pack's closure order, dependencies
 * first, then the enhancement id; DC-11); this value keeps that order and judges nothing.
 *
 * @param prompt the stored text of the prompt in force, unchanged; empty when the step has no prompt
 * @param promptPackId the configured identifier of the pack that holds the prompt in force; empty when the step has no
 *     prompt
 * @param slots every slot the prompt declares, in declaration order, filled or not
 */
public record EffectivePrompt(String prompt, Optional<String> promptPackId, List<Slot> slots) {

    /** The answer for a step with no prompt companion: no text, no pack and no slot. */
    public static final EffectivePrompt NONE = new EffectivePrompt("", Optional.empty(), List.of());

    /**
     * Checks and copies the fields.
     *
     * @param prompt the prompt's text
     * @param promptPackId the pack of the prompt
     * @param slots the declared slots
     * @throws IllegalArgumentException when no pack is named and there is text or a slot: only a prompt a pack holds
     *     has any
     */
    public EffectivePrompt {
        Objects.requireNonNull(prompt, "prompt");
        Objects.requireNonNull(promptPackId, "promptPackId");
        slots = List.copyOf(Objects.requireNonNull(slots, "slots"));
        if (promptPackId.isEmpty() && (!prompt.isEmpty() || !slots.isEmpty())) {
            throw new IllegalArgumentException(
                    "A step with no prompt has no text or slot; the pack of the prompt is not named.");
        }
    }

    /**
     * One slot the prompt in force declares, with the fragments that fill it.
     *
     * @param slot the slot's id, {@code <namespace>:<name>}, as the prompt declares it
     * @param fragments its fragments, in order; empty when no enhancement in force fills it
     */
    public record Slot(String slot, List<Fragment> fragments) {

        /**
         * Checks and copies the fields.
         *
         * @param slot the slot's id
         * @param fragments its fragments
         */
        public Slot {
            Objects.requireNonNull(slot, "slot");
            fragments = List.copyOf(Objects.requireNonNull(fragments, "fragments"));
        }
    }

    /**
     * One fragment of a slot, with where it came from.
     *
     * @param packId the configured identifier of the pack that holds the winning copy of the enhancement
     * @param packName the descriptor {@code name} of that pack
     * @param enhancement the enhancement's id, without its kind
     * @param text the fragment's text
     */
    public record Fragment(String packId, String packName, String enhancement, String text) {

        /**
         * Checks the fields.
         *
         * @param packId the enhancing pack
         * @param packName its descriptor name
         * @param enhancement the enhancement's id
         * @param text the fragment's text
         */
        public Fragment {
            Objects.requireNonNull(packId, "packId");
            Objects.requireNonNull(packName, "packName");
            Objects.requireNonNull(enhancement, "enhancement");
            Objects.requireNonNull(text, "text");
        }
    }
}
