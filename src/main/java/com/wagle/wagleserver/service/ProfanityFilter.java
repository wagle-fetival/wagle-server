package com.wagle.wagleserver.service;

import java.util.Optional;

/**
 * 욕설/비속어 감지기. 구현체를 교체하면(예: AI 모델 연동) 사용하는 쪽 코드는 그대로 둘 수 있다.
 * 1차 구현은 {@link KeywordProfanityFilter} (키워드 + 정규식).
 */
public interface ProfanityFilter {

    /**
     * @param text 검사할 문장
     * @return 감지되면 감지된 단어(로그 기록용), 아니면 empty
     */
    Optional<String> detect(String text);
}
