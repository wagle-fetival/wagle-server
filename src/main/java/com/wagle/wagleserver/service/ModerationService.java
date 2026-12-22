package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** 사용자 작성 글(채팅, 후기) 욕설 검열. 감지되면 BadWording에 기록하고 PROFANITY_DETECTED(400) */
@Service
public class ModerationService {

    /** BadWording.action 값 */
    public static final String ACTION_BLOCKED_CHAT = "BLOCKED_CHAT";
    public static final String ACTION_BLOCKED_REVIEW = "BLOCKED_REVIEW";

    private static final Logger log = LoggerFactory.getLogger(ModerationService.class);
    private static final int MAX_LOGGED_WORD_LENGTH = 255;

    private final ProfanityFilter profanityFilter;
    private final BadWordingService badWordingService;

    public ModerationService(ProfanityFilter profanityFilter, BadWordingService badWordingService) {
        this.profanityFilter = profanityFilter;
        this.badWordingService = badWordingService;
    }

    public void assertClean(String text, Long userId, String action) {
        Optional<String> detected = profanityFilter.detect(text);
        if (detected.isEmpty()) {
            return;
        }
        try {
            String word = detected.get();
            badWordingService.record(userId,
                    word.length() > MAX_LOGGED_WORD_LENGTH ? word.substring(0, MAX_LOGGED_WORD_LENGTH) : word,
                    action);
        } catch (RuntimeException e) {
            // 기록 실패와 관계없이 차단은 유지
            log.error("욕설 감지 기록 저장 실패", e);
        }
        throw new BusinessException(ErrorCode.PROFANITY_DETECTED);
    }
}
