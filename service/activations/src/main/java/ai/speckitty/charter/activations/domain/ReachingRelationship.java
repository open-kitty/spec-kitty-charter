package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.kernel.domain.RelationType;
import java.util.Objects;
import java.util.Optional;

/**
 * An authored {@code requires} or {@code suggests} relationship by which a read reached an artifact, or came upon a
 * requirement the activation does not adopt (#782). It carries its author's words and decides nothing: {@code when} is
 * never evaluated.
 *
 * @param source the URN of the artifact that writes the relationship
 * @param relation the relation
 * @param when the condition its author states, if any
 * @param reason the reason its author gives, if any
 */
public record ReachingRelationship(
        String source, RelationType relation, Optional<String> when, Optional<String> reason) {

    /**
     * Checks the fields.
     *
     * @param source the source's URN
     * @param relation the relation
     * @param when the condition
     * @param reason the reason
     */
    public ReachingRelationship {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(relation, "relation");
        Objects.requireNonNull(when, "when");
        Objects.requireNonNull(reason, "reason");
    }
}
