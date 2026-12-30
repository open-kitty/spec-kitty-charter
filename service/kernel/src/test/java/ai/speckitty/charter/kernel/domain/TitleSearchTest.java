package ai.speckitty.charter.kernel.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TitleSearchTest {

    @Test
    void everyWordOccursInAnyOrderAndCase() {
        TitleSearch search = new TitleSearch("  GATE \t guard ");

        assertThat(search.matches("Guard at the gateway")).isTrue();
        assertThat(search.matches("Guard at the door")).isFalse();
    }

    @Test
    void aLetterReadsAlikeWhereverItStandsInAWord() {
        assertThat(new TitleSearch("\u039f\u0394\u039f\u03a3").matches("\u039f\u0394\u039f\u03a3\u0397\u039c\u0391"))
                .isTrue();
    }
}
