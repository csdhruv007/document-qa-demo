package com.example.docqa.question;

import java.util.List;

/** An answer in parts, so that each statement keeps the sources it came from. */
public record Answer(Status status, List<Part> parts) {

    public enum Status {
        /** Written by the model from the passages. */
        ANSWERED,
        /** No model is configured: the passages are the result. */
        PASSAGES_ONLY,
        /** Nothing in the documents is close to the question, so the model was not asked. */
        NO_MATCH,
        /** The model declined to answer. */
        DECLINED
    }

    /** @param sources positions in the list of passages, starting at 0 */
    public record Part(String text, List<Integer> sources) {}

    public static Answer of(List<Part> parts) {
        return new Answer(Status.ANSWERED, parts);
    }

    public static Answer passagesOnly() {
        return new Answer(Status.PASSAGES_ONLY, List.of());
    }

    static Answer noMatch() {
        return new Answer(Status.NO_MATCH, List.of());
    }

    static Answer declined() {
        return new Answer(Status.DECLINED, List.of());
    }
}
