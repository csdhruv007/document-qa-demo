package com.example.docqa;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.example.docqa.question.Answer;
import com.example.docqa.question.AnswerGenerator;
import com.example.docqa.question.ClaudeAnswerGenerator;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2q.AllMiniLmL6V2QuantizedEmbeddingModel;
import java.time.Duration;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AiConfig {

    @Bean
    EmbeddingModel embeddingModel() {
        return new AllMiniLmL6V2QuantizedEmbeddingModel();
    }

    @Bean
    AnswerGenerator answerGenerator(AppProperties properties) {
        var ai = properties.ai();
        if (ai.apiKey().isBlank()) {
            LoggerFactory.getLogger(AiConfig.class)
                    .info("ANTHROPIC_API_KEY is not set: questions return matching passages without a written answer");
            return (question, passages) -> Answer.passagesOnly();
        }
        var client = AnthropicOkHttpClient.builder()
                .apiKey(ai.apiKey())
                .timeout(Duration.ofSeconds(60))
                .build();
        return new ClaudeAnswerGenerator(client, ai.model());
    }
}
