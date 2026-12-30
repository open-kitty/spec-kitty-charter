package ai.speckitty.charter.kernel.domain;

import java.util.Arrays;
import java.util.stream.Stream;

/**
 * A search on the title of an artifact, as both list reads take it: every word asked occurs in the title, in any order
 * and wherever it stands, upper and lower case alike.
 *
 * @param text the words as they were asked, apart by white space; at least one
 */
public record TitleSearch(String text) {

    /**
     * Checks that the text holds a word.
     *
     * @param text the words
     * @throws IllegalArgumentException when there is none
     */
    public TitleSearch {
        if (words(text).findAny().isEmpty()) {
            throw new IllegalArgumentException("a title search names at least one word");
        }
    }

    /**
     * Whether a title holds every word.
     *
     * @param title the title
     * @return true when it does
     */
    public boolean matches(String title) {
        return words(folded(text)).allMatch(folded(title)::contains);
    }

    private static Stream<String> words(String text) {
        return Arrays.stream(text.split("\\s+")).filter(word -> !word.isEmpty());
    }

    /** One character for one, so that a letter reads alike wherever it stands in a word. */
    private static String folded(String text) {
        return text.codePoints()
                .map(character -> Character.toLowerCase(Character.toUpperCase(character)))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }
}
