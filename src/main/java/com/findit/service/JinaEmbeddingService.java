
package com.findit.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class JinaEmbeddingService {

    private static final Logger LOG = LoggerFactory.getLogger(JinaEmbeddingService.class);
    private static final String MODEL =
            "jina-embeddings-v5.1-omni-small";

    private final WebClient jinaWebClient;

    public JinaEmbeddingService(WebClient jinaWebClient) {
        this.jinaWebClient = jinaWebClient;
    }

    public List<Double> generateTextEmbedding(String text, String task) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text cannot be empty");
        }

        return generateEmbedding(Map.of("text", text), task);
    }

    public List<Double> generateImageEmbedding(String imageUrl, String task) {
        if (imageUrl == null || imageUrl.isBlank()) {
            throw new IllegalArgumentException("Image URL cannot be empty");
        }

        return generateEmbedding(Map.of("image", imageUrl), task);
    }

    private List<Double> generateEmbedding(
            Map<String, Object> input, String task) {

        Map<String, Object> request = Map.of(
                "model", MODEL,
                "task", task,
                "normalized", true,
                "input", List.of(input)
        );

        Map<String, Object> response = jinaWebClient.post()
                .uri("/embeddings")
                .bodyValue(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, upstream -> {
                    int status = upstream.statusCode().value();
                    LOG.warn("Jina returned HTTP {}. Falling back to traditional matching.", status);
                    return upstream.releaseBody().thenReturn(
                            new IllegalStateException("Jina request failed with HTTP " + status));
                })
                .bodyToMono(
                        new ParameterizedTypeReference<Map<String, Object>>() {})
                .block();

        if (response == null) {
            throw new RuntimeException("Empty response from Jina AI");
        }

        Object dataObject = response.get("data");

        if (!(dataObject instanceof List<?> data) || data.isEmpty()) {
            throw new RuntimeException(
                    "Invalid embedding response from Jina AI");
        }

        Object firstResult = data.get(0);

        if (!(firstResult instanceof Map<?, ?> result)) {
            throw new RuntimeException("Invalid embedding data");
        }

        Object embeddingObject = result.get("embedding");

        if (!(embeddingObject instanceof List<?> values)
                || values.isEmpty()) {
            throw new RuntimeException("Embedding data is missing");
        }

        List<Double> embedding = new ArrayList<>();

        for (Object value : values) {
            if (!(value instanceof Number number)) {
                throw new RuntimeException(
                        "Invalid value in embedding vector");
            }

            embedding.add(number.doubleValue());
        }

        return embedding;
    }
}
