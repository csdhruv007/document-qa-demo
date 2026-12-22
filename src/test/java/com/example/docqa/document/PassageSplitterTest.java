package com.example.docqa.document;

import static com.example.docqa.document.PassageSplitter.MAX_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PassageSplitterTest {

    @Test
    void joinsShortParagraphs() {
        assertThat(PassageSplitter.split("Title\n\nFirst.\r\n \r\nSecond.\n")).containsExactly("Title\n\nFirst.\n\nSecond.");
    }

    @Test
    void startsANewPassageWhenTheNextParagraphDoesNotFit() {
        String a = "a".repeat(200);
        String b = "b".repeat(200);
        assertThat(PassageSplitter.split(a + "\n\n" + b)).containsExactly(a, b);
    }

    @Test
    void cutsLongParagraphsBetweenSentences() {
        String sentence = "This sentence is repeated to make a long paragraph. ";
        var passages = PassageSplitter.split(sentence.repeat(40));

        assertThat(passages).hasSizeGreaterThan(1).allSatisfy(p -> {
            assertThat(p).endsWith("paragraph.").startsWith("This");
            assertThat(p.length()).isLessThanOrEqualTo(MAX_LENGTH);
        });
        assertThat(String.join(" ", passages)).isEqualTo(sentence.repeat(40).strip());
    }

    @Test
    void cutsBetweenWordsWhenThereIsNoSentenceEnd() {
        var passages = PassageSplitter.split("word ".repeat(300));
        assertThat(passages).allSatisfy(p -> assertThat(p).startsWith("word").endsWith("word"));
        assertThat(String.join(" ", passages)).isEqualTo("word ".repeat(300).strip());
    }

    @Test
    void keepsEveryCharacterOfTextWithoutSpaces() {
        String text = "x".repeat(MAX_LENGTH - 1) + "😀" + "y".repeat(MAX_LENGTH);
        var passages = PassageSplitter.split(text);
        assertThat(String.join("", passages)).isEqualTo(text);
        assertThat(passages.getFirst()).isEqualTo("x".repeat(MAX_LENGTH - 1));
    }
}
