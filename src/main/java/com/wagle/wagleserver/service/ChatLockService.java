package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.ChatLockStatus;
import com.wagle.wagleserver.entity.Festival;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.FestivalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 축제별 채팅방 잠금. 시간이 지정된 잠금은 별도 스케줄러 없이 조회 시점에 만료 여부를 판단한다. */
@Service
public class ChatLockService {

    private static final int MAX_MINUTES = 60 * 24 * 7; // 최대 7일
    private static final int MAX_REASON_LENGTH = 200;

    private final FestivalRepository festivalRepository;

    public ChatLockService(FestivalRepository festivalRepository) {
        this.festivalRepository = festivalRepository;
    }

    @Transactional
    public ChatLockStatus lock(Long festivalId, Integer minutes, String reason) {
        if (minutes != null && (minutes < 1 || minutes > MAX_MINUTES)) {
            throw new IllegalArgumentException("잠금 시간은 1분 이상 " + MAX_MINUTES + "분 이하여야 합니다.");
        }
        if (reason != null && reason.length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException("잠금 사유는 " + MAX_REASON_LENGTH + "자 이하여야 합니다.");
        }

        Festival festival = findFestival(festivalId);
        festival.setChatLocked(true);
        festival.setChatLockedUntil(minutes == null ? null : LocalDateTime.now().plusMinutes(minutes));
        festival.setChatLockReason(reason == null || reason.isBlank() ? null : reason.trim());
        return toStatus(festival);
    }

    @Transactional
    public ChatLockStatus unlock(Long festivalId) {
        Festival festival = findFestival(festivalId);
        festival.setChatLocked(false);
        festival.setChatLockedUntil(null);
        festival.setChatLockReason(null);
        return toStatus(festival);
    }

    @Transactional(readOnly = true)
    public ChatLockStatus getStatus(Long festivalId) {
        return toStatus(findFestival(festivalId));
    }

    /** 채팅 전송 전에 호출. 잠겨 있으면 CHAT_LOCKED 예외 */
    @Transactional(readOnly = true)
    public void assertNotLocked(Long festivalId) {
        if (isLocked(findFestival(festivalId))) {
            throw new BusinessException(ErrorCode.CHAT_LOCKED);
        }
    }

    private Festival findFestival(Long festivalId) {
        return festivalRepository.findById(festivalId)
                .orElseThrow(() -> new RuntimeException("축제를 찾을 수 없습니다."));
    }

    private boolean isLocked(Festival festival) {
        if (!Boolean.TRUE.equals(festival.getChatLocked())) {
            return false;
        }
        LocalDateTime until = festival.getChatLockedUntil();
        return until == null || until.isAfter(LocalDateTime.now());
    }

    private ChatLockStatus toStatus(Festival festival) {
        if (!isLocked(festival)) {
            return new ChatLockStatus(false, null, null);
        }
        return new ChatLockStatus(true, festival.getChatLockedUntil(), festival.getChatLockReason());
    }
}
