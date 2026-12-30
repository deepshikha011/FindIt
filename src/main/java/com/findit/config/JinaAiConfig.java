package com.findit.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Configuration
public class JinaAiConfig {
    private static final Logger log = LoggerFactory.getLogger(JinaAiConfig.class);

    @Bean
    public WebClient jinaWebClient(@Value("${jina.api.key:}") String configuredKey) {
        // trim() removes ASCII paste artifacts such as 0x16 at the edges only.
        String key = configuredKey.trim();
        WebClient.Builder client = WebClient.builder().baseUrl("https://api.jina.ai/v1");

        if (!key.matches("[A-Za-z0-9._~+/-]+=*")) {
            log.warn("JINA_API_KEY is {}. Using traditional matching until the key is corrected and the backend restarted.",
                    key.isEmpty() ? "missing" : "malformed");
            return client.filter((request, next) -> Mono.error(
                    new IllegalStateException("Jina credentials unavailable"))).build();
        }
        if (!key.equals(configuredKey)) {
            log.warn("Removed surrounding whitespace or control characters from JINA_API_KEY in memory.");
        }
        return client.defaultHeaders(headers -> {
            headers.setBearerAuth(key);
            headers.setContentType(MediaType.APPLICATION_JSON);
        }).build();
    }
}
