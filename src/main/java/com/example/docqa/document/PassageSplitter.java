package com.example.docqa.document;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits a document into passages small enough to embed and to cite. Paragraphs stay whole where possible;
 * short neighbours are joined, and a paragraph that is too long is cut between sentences, then between words.
 */
final class PassageSplitter {

    static final int MAX_LENGTH = 300;

    private PassageSplitter() {}

    static List<String> split(String text) {
        var passages = new ArrayList<String>();
        var current = new StringBuilder();
        for (String paragraph : text.strip().split("\\R\\s*\\R")) {
            for (String piece : fit(paragraph.strip())) {
                if (!current.isEmpty() && current.length() + 2 + piece.length() > MAX_LENGTH) {
                    passages.add(current.toString());
                    current.setLength(0);
                }
                if (!current.isEmpty()) {
                    current.append("\n\n");
                }
                current.append(piece);
            }
        }
        if (!current.isEmpty()) {
            passages.add(current.toString());
        }
        return passages;
    }

    private static List<String> fit(String paragraph) {
        var pieces = new ArrayList<String>();
        String rest = paragraph;
        while (rest.length() > MAX_LENGTH) {
            int cut = cutPoint(rest);
            pieces.add(rest.substring(0, cut).strip());
            rest = rest.substring(cut).strip();
        }
        if (!rest.isEmpty()) {
            pieces.add(rest);
        }
        return pieces;
    }

    private static int cutPoint(String text) {
        int sentence = -1;
        int word = -1;
        for (int i = 1; i <= MAX_LENGTH; i++) {
            if (Character.isWhitespace(text.charAt(i))) {
                word = i;
                if (".!?".indexOf(text.charAt(i - 1)) >= 0) {
                    sentence = i;
                }
            }
        }
        if (sentence > 0) {
            return sentence;
        }
        if (word > 0) {
            return word;
        }
        // No space at all: cut anywhere except inside a two-character symbol such as an emoji.
        return Character.isHighSurrogate(text.charAt(MAX_LENGTH - 1)) ? MAX_LENGTH - 1 : MAX_LENGTH;
    }
}
