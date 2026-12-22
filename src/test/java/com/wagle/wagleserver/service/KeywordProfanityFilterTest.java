package com.wagle.wagleserver.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class KeywordProfanityFilterTest {

    private final KeywordProfanityFilter filter = new KeywordProfanityFilter();

    @ParameterizedTest
    @ValueSource(strings = {
            "아 시발", "시1발 진짜", "씨.발", "씨이이발", "ㅅㅂ", "ㅅ.ㅂ", "병신아", "븅신", "개새끼 부스",
            "존나 별로", "지랄하네", "F.U.C.K this", "fuuuck", "SHIT", "좆같네"
    })
    void 욕설_감지(String text) {
        assertThat(filter.detect(text)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "동백제 화이팅!", "다시 바꿔서 해보자", "다시 발표할게요", "여기가 시발점이야", "고기 씹는 맛",
            "불이 꺼져 있어요", "허리띠를 졸라매고", "시바견 귀여워", "class assignment", "  "
    })
    void 정상_문장은_통과(String text) {
        assertThat(filter.detect(text)).isEmpty();
    }

    @org.junit.jupiter.api.Test
    void null은_통과() {
        assertThat(filter.detect(null)).isEmpty();
    }
}
