package com.example.docqa.question;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.docqa.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class QuestionApiTest extends IntegrationTest {

    @MockitoBean AnswerGenerator generator;

    @BeforeEach
    void addDocuments() throws Exception {
        addDocument("Returns", "Unused items can be sent back within 30 days of delivery for a full refund.");
        addDocument("Shipping", "Standard delivery takes three to five working days. Express arrives the next day.");
        when(generator.answer(any(), any())).thenReturn(Answer.of(List.of(new Answer.Part("Within 30 days.", List.of(0)))));
    }

    @Test
    void findsThePassageByMeaningRatherThanByWords() throws Exception {
        // Shares no significant word with the passage that answers it.
        ask("How long do I have to get my money back?")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passages[0].documentTitle").value("Returns"))
                .andExpect(jsonPath("$.answer.status").value("ANSWERED"))
                .andExpect(jsonPath("$.answer.parts[0].text").value("Within 30 days."))
                .andExpect(jsonPath("$.answer.parts[0].sources[0]").value(0));
    }

    @Test
    void doesNotAskTheModelWhenNothingMatches() throws Exception {
        ask("Which planet has the most moons?")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer.status").value("NO_MATCH"))
                .andExpect(jsonPath("$.passages", hasSize(0)));
        verifyNoInteractions(generator);
    }

    @Test
    void reportsAnUnavailableModelWithoutInternalDetails() throws Exception {
        when(generator.answer(any(), any())).thenThrow(new AnswerUnavailableException(
                HttpStatus.SERVICE_UNAVAILABLE, "Please try again.", new RuntimeException("secret detail")));
        ask("Can I return an item?")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Please try again."))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.not(containsString("secret"))));
    }

    @Test
    void rejectsInvalidQuestions() throws Exception {
        ask(" ").andExpect(status().isBadRequest());
        ask("a".repeat(501)).andExpect(status().isBadRequest());
        verifyNoInteractions(generator);
    }
}
