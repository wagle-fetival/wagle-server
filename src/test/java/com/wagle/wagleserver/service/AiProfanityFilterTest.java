package com.wagle.wagleserver.service;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AiProfanityFilterTest {

    @Test
    void 차단이_아니면_통과() {
        assertThat(AiProfanityFilter.parse(Map.of("blocked", false))).isEmpty();
        assertThat(AiProfanityFilter.parse(null)).isEmpty();
    }

    @Test
    void 차단이면_단어를_돌려준다() {
        assertThat(AiProfanityFilter.parse(Map.of("blocked", true, "word", "시 발"))).contains("시 발");
    }

    @Test
    void 차단인데_단어가_없으면_기본값() {
        Map<String, Object> response=new HashMap<>();
        response.put("blocked", true);
        response.put("word", null);
        assertThat(AiProfanityFilter.parse(response)).contains("AI 감지");
    }

    @Test
    void 꺼져_있으면_호출하지_않고_통과() {
        AiProfanityFilter filter=new AiProfanityFilter(false, "http://localhost:1", 1000);
        assertThat(filter.detect("아무 문장")).isEmpty();
    }

    @Test
    void AI_서버가_없으면_통과() {
        AiProfanityFilter filter=new AiProfanityFilter(true, "http://localhost:1", 500);
        assertThat(filter.detect("아무 문장")).isEmpty();
    }
}
