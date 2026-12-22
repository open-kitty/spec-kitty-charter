package ai.speckitty.charter.kernel.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * The ruled order of artifacts held by the packs of one closure (DC-14, amending the operator ruling of 2026-11-12 on
 * #439): an artifact whose pack another's pack builds on comes before it, and artifacts whose packs are unrelated, or
 * the same pack, follow a tie-break, the URN where the order decides a mark. Among related packs it keeps the order the
 * levels gave; among unrelated packs it gives the tie-break's order. Nothing here reads a level: a pack is a pack.
 *
 * <p>It is the smallest topological order under the tie-break: each next artifact is the first, by the tie-break, of
 * those whose pack builds on no pack of an artifact still to place. A closure that composed has no dependency cycle;
 * should the relation have one, the first remaining artifact is placed so the order is still total.
 */
public final class DependencyOrder {

    private DependencyOrder() {}

    /**
     * Orders artifacts by the dependency order of their packs, then by a tie-break.
     *
     * @param items the artifacts to order
     * @param packOf the pack that holds an artifact's version in force
     * @param buildsOn whether the first pack builds on the second, directly or through others
     * @param tieBreak the order of artifacts whose packs are unrelated or the same
     * @param <T> the artifact type
     * @param <P> the pack type
     * @return the artifacts in the ruled order
     */
    public static <T, P> List<T> sorted(
            Collection<T> items, Function<T, P> packOf, BiPredicate<P, P> buildsOn, Comparator<? super T> tieBreak) {
        Objects.requireNonNull(packOf, "packOf");
        Objects.requireNonNull(buildsOn, "buildsOn");
        List<T> remaining = new ArrayList<>(Objects.requireNonNull(items, "items"));
        remaining.sort(Objects.requireNonNull(tieBreak, "tieBreak"));
        List<T> ordered = new ArrayList<>(remaining.size());
        while (!remaining.isEmpty()) {
            int next = 0;
            for (int i = 0; i < remaining.size(); i++) {
                if (buildsOnNoneOf(remaining.get(i), remaining, packOf, buildsOn)) {
                    next = i;
                    break;
                }
            }
            ordered.add(remaining.remove(next));
        }
        return List.copyOf(ordered);
    }

    private static <T, P> boolean buildsOnNoneOf(
            T item, List<T> remaining, Function<T, P> packOf, BiPredicate<P, P> buildsOn) {
        P pack = packOf.apply(item);
        for (T other : remaining) {
            P otherPack = packOf.apply(other);
            if (!otherPack.equals(pack) && buildsOn.test(pack, otherPack)) {
                return false;
            }
        }
        return true;
    }
}
