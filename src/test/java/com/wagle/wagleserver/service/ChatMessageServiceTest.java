package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.ChatMessageResponse;
import com.wagle.wagleserver.entity.ChatMessage;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.ChatMessageRepository;
import com.wagle.wagleserver.repository.FestivalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatMessageServiceTest {

    private ChatMessageRepository chatMessageRepository;
    private FestivalRepository festivalRepository;
    private ChatLockService chatLockService;
    private ModerationService moderationService;
    private ChatMessageService chatMessageService;

    @BeforeEach
    void setUp() {
        chatMessageRepository = mock(ChatMessageRepository.class);
        festivalRepository = mock(FestivalRepository.class);
        chatLockService = mock(ChatLockService.class);
        moderationService = mock(ModerationService.class);
        chatMessageService = new ChatMessageService(chatMessageRepository, festivalRepository, chatLockService, moderationService);
        when(chatMessageRepository.save(any())).thenAnswer(invocation -> {
            ChatMessage message = invocation.getArgument(0);
            message.setId(10L);
            return message;
        });
        when(festivalRepository.existsById(1L)).thenReturn(true);
    }

    @Test
    void 전송_잠금확인_검열_후_저장_응답에_userId_없음() {
        ChatMessageResponse response = chatMessageService.send(1L, "  화이팅  ", 5L);

        InOrder order = inOrder(chatLockService, moderationService, chatMessageRepository);
        order.verify(chatLockService).assertNotLocked(1L);
        order.verify(moderationService).assertClean("화이팅", 5L, ModerationService.ACTION_BLOCKED_CHAT);
        ArgumentCaptor<ChatMessage> saved = ArgumentCaptor.forClass(ChatMessage.class);
        order.verify(chatMessageRepository).save(saved.capture());

        assertThat(saved.getValue().getUserId()).isEqualTo(5L);
        assertThat(response.messageId()).isEqualTo(10L);
        assertThat(response.content()).isEqualTo("화이팅");
        assertThat(ChatMessageResponse.class.getRecordComponents())
                .extracting(c -> c.getName())
                .doesNotContain("userId");
    }

    @Test
    void 잠겨있으면_검열과_저장_안함() {
        doThrow(new BusinessException(ErrorCode.CHAT_LOCKED)).when(chatLockService).assertNotLocked(1L);

        assertThatThrownBy(() -> chatMessageService.send(1L, "화이팅", 5L))
                .isInstanceOf(BusinessException.class);
        verify(moderationService, never()).assertClean(any(), any(), any());
        verify(chatMessageRepository, never()).save(any());
    }

    @Test
    void 빈_내용과_200자_초과는_400() {
        assertThatThrownBy(() -> chatMessageService.send(1L, "   ", 5L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CHAT_CONTENT_EMPTY);
        assertThatThrownBy(() -> chatMessageService.send(1L, "a".repeat(201), 5L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CHAT_CONTENT_TOO_LONG);
        verify(chatMessageRepository, never()).save(any());
    }

    @Test
    void afterId_없으면_최신50개를_오래된순으로() {
        when(chatMessageRepository.findTop50ByFestivalIdOrderByIdDesc(1L))
                .thenReturn(List.of(message(3L), message(2L), message(1L)));

        assertThat(chatMessageService.getMessages(1L, null))
                .extracting(ChatMessageResponse::messageId).containsExactly(1L, 2L, 3L);
    }

    @Test
    void afterId_있으면_이후_메시지() {
        when(chatMessageRepository.findTop100ByFestivalIdAndIdGreaterThanOrderByIdAsc(1L, 2L))
                .thenReturn(List.of(message(3L), message(4L)));

        assertThat(chatMessageService.getMessages(1L, 2L))
                .extracting(ChatMessageResponse::messageId).containsExactly(3L, 4L);
    }

    @Test
    void 없는_축제_조회는_예외() {
        assertThatThrownBy(() -> chatMessageService.getMessages(999L, null))
                .hasMessage("축제를 찾을 수 없습니다.");
    }

    private ChatMessage message(Long id) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setFestivalId(1L);
        message.setContent("m" + id);
        return message;
    }
}
