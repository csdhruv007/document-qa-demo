package com.example.docqa.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.docqa.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DocumentApiTest extends IntegrationTest {

    @Test
    void addsAndListsADocument() throws Exception {
        addDocument(" Handbook ", "a".repeat(200) + "\n\n" + "b".repeat(200))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Handbook"))
                .andExpect(jsonPath("$.passages").value(2));

        http.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Handbook"));
    }

    @Test
    void deletingADocumentRemovesItsPassages() throws Exception {
        String id = id(addDocument("Handbook", "Some text."));

        http.perform(delete("/api/documents/" + id)).andExpect(status().isNoContent());

        assertThat(db.queryForObject("SELECT count(*) FROM passages", Integer.class)).isZero();
        http.perform(delete("/api/documents/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidDocuments() throws Exception {
        addDocument(" ", "text").andExpect(status().isBadRequest());
        addDocument("Empty", "  \n ").andExpect(status().isBadRequest());
        addDocument("Too long", "a".repeat(200_001)).andExpect(status().isBadRequest());
        assertThat(db.queryForObject("SELECT count(*) FROM documents", Integer.class)).isZero();
    }

    @Test
    void unknownDocumentIsNotFound() throws Exception {
        http.perform(delete("/api/documents/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }
}
