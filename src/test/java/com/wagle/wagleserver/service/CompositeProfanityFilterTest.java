package com.wagle.wagleserver.service;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CompositeProfanityFilterTest {

    static class FakeAiFilter extends AiProfanityFilter {
        int callCount=0;
        Optional<String> result=Optional.empty();

        FakeAiFilter() {
            super(false, "http://localhost:1", 1000);
        }

        @Override
        public Optional<String> detect(String text) {
            callCount=callCount+1;
            return result;
        }
    }

    @Test
    void 키워드에서_걸리면_AI는_호출하지_않는다() {
        FakeAiFilter ai=new FakeAiFilter();
        CompositeProfanityFilter filter=new CompositeProfanityFilter(new KeywordProfanityFilter(), ai);

        assertThat(filter.detect("시발")).isPresent();
        assertThat(ai.callCount).isEqualTo(0);
    }

    @Test
    void 키워드를_통과하면_AI_결과를_쓴다() {
        FakeAiFilter ai=new FakeAiFilter();
        ai.result=Optional.of("우회 욕설");
        CompositeProfanityFilter filter=new CompositeProfanityFilter(new KeywordProfanityFilter(), ai);

        assertThat(filter.detect("평범해 보이는 문장")).contains("우회 욕설");
        assertThat(ai.callCount).isEqualTo(1);
    }

    @Test
    void 둘_다_통과하면_통과() {
        FakeAiFilter ai=new FakeAiFilter();
        CompositeProfanityFilter filter=new CompositeProfanityFilter(new KeywordProfanityFilter(), ai);

        assertThat(filter.detect("공연 최고예요")).isEmpty();
    }
}
