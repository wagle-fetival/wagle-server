package com.wagle.wagleserver.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@Component
public class AiProfanityFilter implements ProfanityFilter {

    private static final Logger log=LoggerFactory.getLogger(AiProfanityFilter.class);

    private final boolean enabled;
    private final RestClient restClient;

    public AiProfanityFilter(@Value("${app.ai.enabled:false}") boolean enabled,
                             @Value("${app.ai.url:http://wagle-ai:8000}") String url,
                             @Value("${app.ai.timeout-ms:3000}") int timeoutMs) {
        this.enabled=enabled;
        SimpleClientHttpRequestFactory factory=new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient=RestClient.builder()
                .baseUrl(url)
                .requestFactory(factory)
                .build();
    }

    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public Optional<String> detect(String text) {
        if (!enabled||text==null||text.isBlank()) {
            return Optional.empty();
        }
        try {
            Map<?, ?> response=restClient.post()
                    .uri("/moderate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("text", text))
                    .retrieve()
                    .body(Map.class);
            return parse(response);
        } catch (RuntimeException e) {
            log.warn("AI 검열 서버 호출 실패, 키워드 검사 결과만 사용합니다: {}", e.getMessage());
            return Optional.empty();
        }
    }

    static Optional<String> parse(Map<?, ?> response) {
        if (response==null||!Boolean.TRUE.equals(response.get("blocked"))) {
            return Optional.empty();
        }
        Object word=response.get("word");
        String result=word==null?"":word.toString().trim();
        return Optional.of(result.isEmpty()?"AI 감지":result);
    }
}
