package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.ChatMessageResponse;
import com.wagle.wagleserver.entity.ChatMessage;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.ChatMessageRepository;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ChatMessageService {

    public static final int MAX_CONTENT_LENGTH = 200;

    private final ChatMessageRepository chatMessageRepository;
    private final FestivalRepository festivalRepository;
    private final ChatLockService chatLockService;
    private final ModerationService moderationService;
    private final UserRepository userRepository;

    public ChatMessageService(ChatMessageRepository chatMessageRepository,
                              FestivalRepository festivalRepository,
                              ChatLockService chatLockService,
                              ModerationService moderationService,
                              UserRepository userRepository) {
        this.chatMessageRepository = chatMessageRepository;
        this.festivalRepository = festivalRepository;
        this.chatLockService = chatLockService;
        this.moderationService = moderationService;
        this.userRepository = userRepository;
    }

    /**
     * 응원 톡 전송. 순서: 내용 검사 → 채팅 잠금 확인(없는 축제면 400) → 욕설 검열 → 저장
     * 응답에는 보낸 사람 닉네임(users.name)을 포함하고 userId는 내려주지 않는다.
     */
    public ChatMessageResponse send(Long festivalId, String content, Long loginUserId) {
        String trimmed = content == null ? "" : content.trim();
        if (trimmed.isEmpty()) {
            throw new BusinessException(ErrorCode.CHAT_CONTENT_EMPTY);
        }
        if (trimmed.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(ErrorCode.CHAT_CONTENT_TOO_LONG);
        }

        chatLockService.assertNotLocked(festivalId);
        moderationService.assertClean(trimmed, loginUserId, ModerationService.ACTION_BLOCKED_CHAT);

        ChatMessage message = new ChatMessage();
        message.setFestivalId(festivalId);
        message.setUserId(loginUserId);
        message.setContent(trimmed);
        ChatMessage saved = chatMessageRepository.save(message);
        String nickname = userRepository.findById(loginUserId).map(User::getName).orElse(null);
        return ChatMessageResponse.of(saved, nickname);
    }

    /**
     * 메시지 조회 (오래된 → 최신 순).
     * afterId 없음: 최신 50개 / afterId 있음: 그 이후 새 메시지 최대 100개 (폴링용)
     */
    public List<ChatMessageResponse> getMessages(Long festivalId, Long afterId) {
        if (!festivalRepository.existsById(festivalId)) {
            throw new RuntimeException("축제를 찾을 수 없습니다.");
        }
        List<ChatMessage> messages;
        if (afterId == null) {
            messages = new ArrayList<>(chatMessageRepository.findTop50ByFestivalIdOrderByIdDesc(festivalId));
            Collections.reverse(messages);
        } else {
            messages = chatMessageRepository.findTop100ByFestivalIdAndIdGreaterThanOrderByIdAsc(festivalId, afterId);
        }
        return toResponses(messages);
    }

    // 보낸 사람 닉네임은 한 번에 조회해서 N+1 쿼리를 피한다 (탈퇴한 사용자는 null)
    private List<ChatMessageResponse> toResponses(List<ChatMessage> messages) {
        List<Long> userIds = messages.stream().map(ChatMessage::getUserId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> nicknames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getUserId, User::getName));
        return messages.stream()
                .map(m -> ChatMessageResponse.of(m, m.getUserId() == null ? null : nicknames.get(m.getUserId())))
                .toList();
    }

    public ChatMessage createMessage(ChatMessage message) {
        return chatMessageRepository.save(message);
    }

    public List<ChatMessage> getAllMessages() {
        return chatMessageRepository.findAll();
    }

    public Optional<ChatMessage> getMessage(Long messageId) {
        return chatMessageRepository.findById(messageId);
    }

    public void deleteMessage(Long messageId) {
        chatMessageRepository.deleteById(messageId);
    }
}