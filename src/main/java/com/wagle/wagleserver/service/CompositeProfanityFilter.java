package com.wagle.wagleserver.service;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Primary
@Component
public class CompositeProfanityFilter implements ProfanityFilter {

    private final KeywordProfanityFilter keywordFilter;
    private final AiProfanityFilter aiFilter;

    public CompositeProfanityFilter(KeywordProfanityFilter keywordFilter, AiProfanityFilter aiFilter) {
        this.keywordFilter=keywordFilter;
        this.aiFilter=aiFilter;
    }

    @Override
    public Optional<String> detect(String text) {
        Optional<String> keywordResult=keywordFilter.detect(text);
        if (keywordResult.isPresent()) {
            return keywordResult;
        }
        return aiFilter.detect(text);
    }
}
