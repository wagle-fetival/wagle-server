package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.ChatMessageResponse;
import com.wagle.wagleserver.entity.ChatMessage;
import com.wagle.wagleserver.entity.Festival;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.ChatMessageRepository;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatMessageServiceTest {

    private ChatMessageRepository chatMessageRepository;
    private FestivalRepository festivalRepository;
    private ChatLockService chatLockService;
    private ModerationService moderationService;
    private UserRepository userRepository;
    private ChatMessageService chatMessageService;

    @BeforeEach
    void setUp() {
        chatMessageRepository = mock(ChatMessageRepository.class);
        festivalRepository = mock(FestivalRepository.class);
        chatLockService = mock(ChatLockService.class);
        moderationService = mock(ModerationService.class);
        userRepository = mock(UserRepository.class);
        chatMessageService = serviceAt("2026-12-28T03:00:00Z"); // 한국 시간 12/28 12:00
        when(festivalRepository.findById(1L)).thenReturn(Optional.of(
                festival(LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 29))));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, "철수")));
        when(chatMessageRepository.save(any())).thenAnswer(invocation -> {
            ChatMessage message = invocation.getArgument(0);
            message.setId(10L);
            return message;
        });
        when(festivalRepository.existsById(1L)).thenReturn(true);
    }

    @Test
    void 전송_잠금확인_검열_후_저장_응답에_userId와_이름_포함() {
        ChatMessageResponse response = chatMessageService.send(1L, "  화이팅  ", 5L);

        InOrder order = inOrder(chatLockService, moderationService, chatMessageRepository);
        order.verify(chatLockService).assertNotLocked(1L);
        order.verify(moderationService).assertClean("화이팅", 5L, ModerationService.ACTION_BLOCKED_CHAT);
        ArgumentCaptor<ChatMessage> saved = ArgumentCaptor.forClass(ChatMessage.class);
        order.verify(chatMessageRepository).save(saved.capture());

        assertThat(saved.getValue().getUserId()).isEqualTo(5L);
        assertThat(response.messageId()).isEqualTo(10L);
        assertThat(response.content()).isEqualTo("화이팅");
        assertThat(response.userId()).isEqualTo(5L);
        assertThat(response.name()).isEqualTo("철수");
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
    void 시작일_0시부터_종료일_자정_직전까지_전송_가능() {
        // 한국 시간 12/28 00:00:00, 12/29 23:59:59
        serviceAt("2026-12-27T15:00:00Z").send(1L, "시작", 5L);
        serviceAt("2026-12-29T14:59:59Z").send(1L, "끝", 5L);

        verify(chatMessageRepository, times(2)).save(any());
    }

    @Test
    void 시작_전날과_종료_다음날은_검열과_저장_안함() {
        // 한국 시간 12/27 23:59:59, 12/30 00:00:00
        assertNotFestivalDay(serviceAt("2026-12-27T14:59:59Z"));
        assertNotFestivalDay(serviceAt("2026-12-29T15:00:00Z"));
    }

    @Test
    void 종료일이_없으면_시작일_하루만_전송_가능() {
        when(festivalRepository.findById(1L))
                .thenReturn(Optional.of(festival(LocalDate.of(2026, 12, 28), null)));

        assertNotFestivalDay(serviceAt("2026-12-29T03:00:00Z"));
        chatMessageService.send(1L, "화이팅", 5L);
        verify(chatMessageRepository).save(any());
    }

    @Test
    void 시작일이_없으면_전송_불가() {
        when(festivalRepository.findById(1L)).thenReturn(Optional.of(festival(null, null)));

        assertNotFestivalDay(chatMessageService);
    }

    @Test
    void 축제_당일이_아니어도_조회는_가능() {
        when(chatMessageRepository.findTop50ByFestivalIdOrderByIdDesc(1L)).thenReturn(List.of(message(1L, 5L)));

        assertThat(serviceAt("2027-01-15T03:00:00Z").getMessages(1L, null)).hasSize(1);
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
    void afterId_없으면_최신50개를_오래된순으로_이름_포함() {
        when(chatMessageRepository.findTop50ByFestivalIdOrderByIdDesc(1L))
                .thenReturn(List.of(message(3L, 6L), message(2L, 99L), message(1L, 5L)));
        when(userRepository.findAllById(any())).thenReturn(List.of(user(5L, "철수"), user(6L, "영희")));

        List<ChatMessageResponse> result = chatMessageService.getMessages(1L, null);

        assertThat(result).extracting(ChatMessageResponse::messageId).containsExactly(1L, 2L, 3L);
        // 99번은 탈퇴한 사용자 → null
        assertThat(result).extracting(ChatMessageResponse::userId).containsExactly(5L, 99L, 6L);
        assertThat(result).extracting(ChatMessageResponse::name).containsExactly("철수", null, "영희");
    }

    @Test
    void afterId_있으면_이후_메시지() {
        when(chatMessageRepository.findTop100ByFestivalIdAndIdGreaterThanOrderByIdAsc(1L, 2L))
                .thenReturn(List.of(message(3L, 5L), message(4L, 5L)));

        assertThat(chatMessageService.getMessages(1L, 2L))
                .extracting(ChatMessageResponse::messageId).containsExactly(3L, 4L);
    }

    @Test
    void 없는_축제_조회는_예외() {
        assertThatThrownBy(() -> chatMessageService.getMessages(999L, null))
                .hasMessage("축제를 찾을 수 없습니다.");
    }

    private void assertNotFestivalDay(ChatMessageService service) {
        assertThatThrownBy(() -> service.send(1L, "화이팅", 5L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CHAT_NOT_FESTIVAL_DAY);
        verify(moderationService, never()).assertClean(any(), any(), any());
        verify(chatMessageRepository, never()).save(any());
    }

    private ChatMessageService serviceAt(String utc) {
        Clock clock = Clock.fixed(Instant.parse(utc), ZoneId.of("Asia/Seoul"));
        return new ChatMessageService(chatMessageRepository, festivalRepository, chatLockService,
                moderationService, userRepository, clock);
    }

    private Festival festival(LocalDate startDate, LocalDate endDate) {
        Festival festival = new Festival();
        festival.setId(1L);
        festival.setStartDate(startDate);
        festival.setEndDate(endDate);
        return festival;
    }

    private ChatMessage message(Long id, Long userId) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setFestivalId(1L);
        message.setUserId(userId);
        message.setContent("m" + id);
        return message;
    }

    private User user(Long id, String name) {
        User user = new User();
        user.setUserId(id);
        user.setName(name);
        return user;
    }
}
