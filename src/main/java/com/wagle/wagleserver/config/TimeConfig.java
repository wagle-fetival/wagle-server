package com.wagle.wagleserver.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * 서버 현재 시각 기준. 공연 시간 등은 한국 시간(KST)으로 저장되므로,
 * 서버(컨테이너) 타임존이 UTC여도 Asia/Seoul 기준으로 비교한다. 테스트에서는 고정 Clock으로 교체 가능.
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Asia/Seoul"));
    }
}
