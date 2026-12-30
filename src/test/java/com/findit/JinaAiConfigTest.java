package com.findit;

import static org.junit.jupiter.api.Assertions.*;

import com.findit.config.JinaAiConfig;
import com.findit.service.JinaEmbeddingService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import reactor.core.publisher.Mono;

class JinaAiConfigTest {
    private final JinaAiConfig config = new JinaAiConfig();

    @ParameterizedTest
    @ValueSource(strings = {"test_fixture", "\026test_fixture", " \ttest_fixture\r\n"})
    void sendsCleanBearerHeaderAndReadsEmbedding(String input) {
        var client = config.jinaWebClient(input).mutate().exchangeFunction(request -> {
            assertEquals("Bearer test_fixture", request.headers().getFirst(HttpHeaders.AUTHORIZATION));
            assertEquals("https://api.jina.ai/v1/embeddings", request.url().toString());
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body("{\"data\":[{\"embedding\":[0.25,0.75]}]}").build());
        }).build();
        assertEquals(List.of(0.25, 0.75),
                new JinaEmbeddingService(client).generateTextEmbedding("sample", "text-matching"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "\026", "inside\026control", "Bearer duplicate", "a\r\nb", "a b"})
    void rejectsBadKeysBeforeNetworkAccess(String input) {
        var client = config.jinaWebClient(input).mutate()
                .exchangeFunction(request -> fail("Unexpected network request")).build();
        assertThrows(IllegalStateException.class, () ->
                new JinaEmbeddingService(client).generateTextEmbedding("sample", "text-matching"));
    }

    @Test
    void upstreamErrorsDoNotExposeResponseBody() {
        var client = config.jinaWebClient("test_fixture").mutate().exchangeFunction(request ->
                Mono.just(ClientResponse.create(HttpStatus.UNAUTHORIZED).body("private details").build())).build();
        var error = assertThrows(IllegalStateException.class, () ->
                new JinaEmbeddingService(client).generateTextEmbedding("sample", "text-matching"));
        assertEquals("Jina request failed with HTTP 401", error.getMessage());
    }
}
