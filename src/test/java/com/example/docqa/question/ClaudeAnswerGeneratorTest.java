package com.example.docqa.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.example.docqa.document.Passage;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Runs the real SDK against a local stand-in for the API, to check what is sent and how replies are read. */
class ClaudeAnswerGeneratorTest {

    private static final List<Passage> PASSAGES = List.of(
            new Passage(UUID.randomUUID(), "Returns", "Refunds within 30 days.", 0.8),
            new Passage(UUID.randomUUID(), "Shipping", "Delivery takes 3 days.", 0.5));

    private HttpServer server;
    private ClaudeAnswerGenerator generator;
    private int status = 200;
    private String reply;
    private volatile JsonNode request;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/v1/messages", exchange -> {
            request = JsonMapper.shared().readTree(exchange.getRequestBody().readAllBytes());
            byte[] body = reply.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        var client = AnthropicOkHttpClient.builder()
                .apiKey("test-key")
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .maxRetries(0)
                .build();
        generator = new ClaudeAnswerGenerator(client, "claude-opus-5-6");
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsPassagesAsCitableDocuments() {
        reply = message("end_turn", "{\"type\": \"text\", \"text\": \"Hi\", \"citations\": null}");
        generator.answer("How long?", PASSAGES);

        assertThat(request.at("/model").asString()).isEqualTo("claude-opus-5-6");
        JsonNode content = request.at("/messages/0/content");
        assertThat(content.size()).isEqualTo(3);
        assertThat(content.at("/0/type").asString()).isEqualTo("document");
        assertThat(content.at("/0/title").asString()).isEqualTo("Returns");
        assertThat(content.at("/0/source/data").asString()).isEqualTo("Refunds within 30 days.");
        assertThat(content.at("/0/citations/enabled").asBoolean()).isTrue();
        assertThat(content.at("/1/title").asString()).isEqualTo("Shipping");
        assertThat(content.at("/2/text").asString()).isEqualTo("How long?");
    }

    @Test
    void linksEachPartToItsSources() {
        reply = message("end_turn", """
                {"type": "text", "text": "You have 30 days.", "citations": [%s, %s]},
                {"type": "text", "text": " Anything else?", "citations": null}"""
                .formatted(citation(1), citation(1)));

        assertThat(generator.answer("How long?", PASSAGES)).isEqualTo(Answer.of(List.of(
                new Answer.Part("You have 30 days.", List.of(1)),
                new Answer.Part(" Anything else?", List.of()))));
    }

    @Test
    void reportsARefusal() {
        reply = message("refusal", "");
        assertThat(generator.answer("?", PASSAGES).status()).isEqualTo(Answer.Status.DECLINED);
    }

    @Test
    void doesNotShowACutOffAnswer() {
        reply = message("max_tokens", "{\"type\": \"text\", \"text\": \"You have\", \"citations\": null}");
        assertFailure(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void mapsServiceErrors() {
        reply = "{\"type\": \"error\", \"error\": {\"type\": \"rate_limit_error\", \"message\": \"slow down\"}}";
        status = 429;
        assertFailure(HttpStatus.SERVICE_UNAVAILABLE);
        status = 500;
        assertFailure(HttpStatus.BAD_GATEWAY);
        server.stop(0);
        assertFailure(HttpStatus.BAD_GATEWAY);
    }

    private void assertFailure(HttpStatus expected) {
        assertThatThrownBy(() -> generator.answer("?", PASSAGES))
                .isInstanceOfSatisfying(AnswerUnavailableException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(expected));
    }

    private static String message(String stopReason, String content) {
        return """
                {"id": "msg_1", "type": "message", "role": "assistant", "model": "claude-opus-5-6",
                 "content": [%s], "stop_reason": "%s", "stop_sequence": null,
                 "usage": {"input_tokens": 1, "output_tokens": 1}}""".formatted(content, stopReason);
    }

    private static String citation(int document) {
        return """
                {"type": "char_location", "cited_text": "text", "document_index": %d, "document_title": "t",
                 "start_char_index": 0, "end_char_index": 4}""".formatted(document);
    }
}
