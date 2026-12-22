package com.example.docqa.question;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.example.docqa.IntegrationTest;
import org.junit.jupiter.api.Test;

class PassagesOnlyTest extends IntegrationTest {

    @Test
    void returnsPassagesWhenNoApiKeyIsSet() throws Exception {
        addDocument("Returns", "Unused items can be sent back within 30 days of delivery for a full refund.");
        ask("Can I return an item?")
                .andExpect(jsonPath("$.answer.status").value("PASSAGES_ONLY"))
                .andExpect(jsonPath("$.passages", hasSize(1)));
    }

    @Test
    void returnsAtMostFourPassagesBestFirst() throws Exception {
        for (int i = 1; i <= 6; i++) {
            addDocument("Returns " + i, "Unused items can be returned within " + i + " days for a refund.");
        }
        addDocument("Exact", "Can I return an item?");
        ask("Can I return an item?")
                .andExpect(jsonPath("$.passages", hasSize(4)))
                .andExpect(jsonPath("$.passages[0].documentTitle").value("Exact"));
    }
}
