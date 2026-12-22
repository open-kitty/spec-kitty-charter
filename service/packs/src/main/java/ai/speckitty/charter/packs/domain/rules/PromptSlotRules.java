package ai.speckitty.charter.packs.domain.rules;

import ai.speckitty.charter.kernel.markdown.PromptSlots;
import ai.speckitty.charter.kernel.validation.ModularRuleset;
import ai.speckitty.charter.kernel.validation.Reason;
import ai.speckitty.charter.kernel.validation.ReasonCode;
import ai.speckitty.charter.kernel.validation.Rule;
import ai.speckitty.charter.packs.domain.PackCodes;
import ai.speckitty.charter.packs.domain.PackContents;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The content rules of a mission type's step prompts (#554, FR-001, T037; FR-007 of ADR-0066): each slot marker is
 * well formed, and a slot holds no text. Each is a kernel rule over the slot parse the one read gives of each step
 * prompt ({@link PackContents#promptSlots()}); it reads no file and knows no surface. A prompt the codec refused is a
 * read fault and has no parse, so it is judged by no slot rule.
 *
 * <p>A slot that holds text is a {@link PackCodes#PROMPT_SLOT_NOT_EMPTY} violation: every readable descriptor declares
 * {@code schema_version} 2.0 (ADR-0095), so ADR-0066's version gate has one side left, and a pack whose descriptor
 * cannot be read is refused whole.
 *
 * <p>The judgement of one prompt is a plain function ({@link #faults(PromptSlots.Parse)}): the rule states each
 * of its faults as a finding, and the store half, which the composing read answers from (S7), records the same faults
 * on the aggregate.
 */
public final class PromptSlotRules {

    /**
     * Each fault of each step prompt's slots, in the read's order of the prompts and then the parse's: a marker that is
     * malformed, repeated, nested or unpaired is one {@link PackCodes#PROMPT_SLOT_MALFORMED}; a slot that holds text is
     * one {@link PackCodes#PROMPT_SLOT_NOT_EMPTY}. Each is at the prompt file, naming the line of the canonical
     * text (and the slot).
     */
    public static final Rule<PackContents> SLOTS = PromptSlotRules::faults;

    /** Every prompt slot rule, in this class's order. */
    public static final ModularRuleset<PackContents> RULES =
            ModularRuleset.<PackContents>emptyRules().must(SLOTS);

    private PromptSlotRules() {}

    static List<Reason> faults(PackContents contents) {
        List<Reason> findings = new ArrayList<>();
        for (PackContents.PromptSlotFacts prompt : contents.promptSlots()) {
            for (Fault fault : faults(prompt.parse())) {
                findings.add(finding(prompt.file(), fault));
            }
        }
        return findings;
    }

    /**
     * One fault of a step prompt's slots: the code the fault's kind picks, and what is wrong.
     *
     * @param code the code, which owns the severity
     * @param reason what is wrong, naming the line of the marker (and the slot); it does not name the file
     */
    public record Fault(ReasonCode code, String reason) {
        /**
         * Checks the fields.
         *
         * @param code the code
         * @param reason the reason
         */
        public Fault {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(reason, "reason");
        }
    }

    /**
     * Judges the slots of one step prompt (FR-007): each fault of its parse, in the parse's order.
     *
     * @param parse the parse of the prompt's canonical text
     * @return one fault per fault of the parse
     */
    public static List<Fault> faults(PromptSlots.Parse parse) {
        List<Fault> faults = new ArrayList<>();
        for (PromptSlots.Fault fault : parse.faults()) {
            String where = "line " + fault.line() + " of the canonical text: ";
            faults.add(
                    switch (fault.kind()) {
                        case MALFORMED -> new Fault(PackCodes.PROMPT_SLOT_MALFORMED, where + fault.reason());
                        case NOT_EMPTY -> {
                            String slot = fault.slot()
                                    .map(id -> "slot " + id + " holds text")
                                    .orElse(fault.reason());
                            yield new Fault(PackCodes.PROMPT_SLOT_NOT_EMPTY, where + slot);
                        }
                    });
        }
        return faults;
    }

    /**
     * One fault as a finding at the prompt file: {@code <file>: <reason>}.
     *
     * @param file the prompt's pack-relative path
     * @param fault the fault
     * @return the finding
     */
    public static Reason finding(String file, Fault fault) {
        return Findings.at(fault.code(), file, List.of(), file + ": " + fault.reason());
    }
}
