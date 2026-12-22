package com.example.docqa;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(Retrieval retrieval, Ai ai) {

    public record Retrieval(int maxPassages, double minScore) {}

    public record Ai(String apiKey, String model) {

        @Override
        public String toString() {
            return "Ai[model=" + model + "]"; // keeps the key out of logs
        }
    }
}
