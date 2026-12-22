package ai.speckitty.charter.kernel.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.Test;

/**
 * The ruled order (DC-14): an item whose pack another's builds on comes first, and items of unrelated packs, or of one
 * pack, follow the tie-break. Each item here is {@code <pack>/<id>}, and the tie-break is the whole text.
 */
class DependencyOrderTest {

    private static List<String> sorted(List<String> items, Map<String, Set<String>> buildsOn) {
        BiPredicate<String, String> on = (dependent, dependency) ->
                buildsOn.getOrDefault(dependent, Set.of()).contains(dependency);
        return DependencyOrder.sorted(
                items, item -> item.substring(0, item.indexOf('/')), on, Comparator.naturalOrder());
    }

    @Test
    void anItemOfAPackBuiltOnComesFirstWhateverTheTieBreak() {
        assertThat(sorted(List.of("a-top/x", "z-base/y"), Map.of("a-top", Set.of("z-base"))))
                .containsExactly("z-base/y", "a-top/x");
    }

    @Test
    void itemsOfUnrelatedPacksOrOfOnePackFollowTheTieBreakWhateverTheirInputOrder() {
        assertThat(sorted(List.of("p/b", "q/c", "p/a"), Map.of())).containsExactly("p/a", "p/b", "q/c");
    }

    @Test
    void anUnrelatedItemTakesItsTieBreakPlaceAmongTheItemsThatCanBePlaced() {
        // top builds on base, side is unrelated: a-top waits for c-base, then precedes m-side by the tie-break.
        assertThat(sorted(List.of("a-top/1", "m-side/1", "c-base/1"), Map.of("a-top", Set.of("c-base"))))
                .containsExactly("c-base/1", "a-top/1", "m-side/1");
    }

    @Test
    void aCycleStillGivesATotalOrderOfEveryItem() {
        assertThat(sorted(List.of("b/1", "a/1"), Map.of("a", Set.of("b"), "b", Set.of("a"))))
                .containsExactly("a/1", "b/1");
    }
}
