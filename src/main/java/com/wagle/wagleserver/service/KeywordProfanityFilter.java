package com.wagle.wagleserver.service;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1차 욕설 감지: 키워드 + 정규식.
 * - 띄어쓰기 단위(토큰)로 나눈 뒤, 토큰 안에 끼워 넣은 숫자/특수문자를 제거하고 검사 ("시1발", "f.u.c.k" 감지)
 * - 띄어쓰기를 지우고 합쳐서 검사하지 않는다: "다시 바꿔" → "다시바꿔"처럼 단어 경계를 넘는 오탐을 막기 위함
 * - 정상 단어 안에 욕설 글자가 들어간 경우("시발점")는 예외 단어로 먼저 제거
 * AI 모델로 교체할 때는 {@link ProfanityFilter}의 다른 구현체를 빈으로 등록하면 된다.
 */
@Component
public class KeywordProfanityFilter implements ProfanityFilter {

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    // 한글(완성형/자모)과 영문 소문자만 남긴다
    private static final Pattern NON_LETTER = Pattern.compile("[^가-힣ㄱ-ㅎㅏ-ㅣa-z]");

    // 욕설 글자가 들어 있지만 정상적인 단어
    private static final List<String> ALLOWED_WORDS = List.of(
            "시발점", "시발역", "시발택시", "다시발", "씹다", "씹어", "씹는", "씹고", "씹었", "씹을", "씹으"
    );

    // 그대로 포함되면 감지
    private static final List<String> KEYWORDS = List.of(
            "시발", "씨발", "씨바", "씨빨", "시빨", "쓰발", "쓰벌", "ㅅㅂ", "ㅆㅂ", "ㅆㅃ",
            "병신", "븅신", "빙신", "ㅂㅅ", "ㅄ",
            "개새끼", "개새기", "개색기", "개색끼", "개세끼", "개쉐끼",
            "좆", "존나", "ㅈㄴ", "지랄", "ㅈㄹ", "염병", "엠창", "느금", "니애미", "니미럴",
            "씹새", "씹년", "씹할", "미친놈", "미친년", "미친새끼",
            "fuck", "shit", "bitch", "asshole", "bastard"
    );

    // 글자를 늘이거나 바꾼 변형 (정규화된 토큰 기준)
    private static final List<Pattern> PATTERNS = List.of(
            Pattern.compile("[씨쓰]+이*[발빨바벌]"),  // 씨이발, 쓰으벌 등
            Pattern.compile("시+이*[발빨]"),          // 시이이발
            Pattern.compile("[병븅빙]+[신쉰]"),
            Pattern.compile("f+u+c+k+"),
            Pattern.compile("s+h+i+t+")
    );

    @Override
    public Optional<String> detect(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        for (String token : WHITESPACE.split(text.trim())) {
            Optional<String> detected = detectInToken(normalize(token));
            if (detected.isPresent()) {
                return detected;
            }
        }
        return Optional.empty();
    }

    private Optional<String> detectInToken(String token) {
        if (token.isEmpty()) {
            return Optional.empty();
        }
        for (String keyword : KEYWORDS) {
            if (token.contains(keyword)) {
                return Optional.of(keyword);
            }
        }
        for (Pattern pattern : PATTERNS) {
            Matcher matcher = pattern.matcher(token);
            if (matcher.find()) {
                return Optional.of(matcher.group());
            }
        }
        return Optional.empty();
    }

    static String normalize(String token) {
        String result = NON_LETTER.matcher(token.toLowerCase(Locale.ROOT)).replaceAll("");
        for (String allowed : ALLOWED_WORDS) {
            result = result.replace(allowed, "");
        }
        return result;
    }
}
