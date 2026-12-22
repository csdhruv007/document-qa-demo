package com.example.docqa;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/** Runs the whole application with a real PostgreSQL and the real embedding model. Never calls the AI service. */
@SpringBootTest(properties = "app.ai.api-key=")
@AutoConfigureMockMvc
@Import(IntegrationTest.Database.class)
public abstract class IntegrationTest {

    @Autowired protected MockMvc http;
    @Autowired protected JdbcTemplate db;
    @Autowired JsonMapper json;

    @TestConfiguration
    static class Database {

        @Bean(destroyMethod = "close")
        EmbeddedPostgres postgres() throws IOException {
            return EmbeddedPostgres.start();
        }

        @Bean
        DynamicPropertyRegistrar databaseProperties(EmbeddedPostgres postgres) {
            return registry -> {
                registry.add("spring.datasource.url", () -> postgres.getJdbcUrl("postgres", "postgres"));
                registry.add("spring.datasource.username", () -> "postgres");
                registry.add("spring.datasource.password", () -> "postgres");
            };
        }
    }

    @BeforeEach
    void removeDocuments() {
        db.update("DELETE FROM documents");
    }

    protected ResultActions addDocument(String title, String content) throws Exception {
        return send("/api/documents", Map.of("title", title, "content", content));
    }

    protected ResultActions ask(String question) throws Exception {
        return send("/api/questions", Map.of("question", question));
    }

    protected static String id(ResultActions response) throws Exception {
        return JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions send(String path, Map<String, String> body) throws Exception {
        return http.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }
}
