package com.example.docqa.question;

import com.example.docqa.document.Passage;
import java.util.List;

/** Writes an answer from the given passages. The model provider sits behind this interface. */
public interface AnswerGenerator {

    /** @throws AnswerUnavailableException when the provider cannot answer right now */
    Answer answer(String question, List<Passage> passages);
}
