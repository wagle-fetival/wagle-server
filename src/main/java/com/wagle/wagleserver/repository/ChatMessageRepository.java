package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** 최초 진입: 최신 메시지 (id 내림차순) */
    List<ChatMessage> findTop50ByFestivalIdOrderByIdDesc(Long festivalId);

    /** 폴링: afterId 이후 새 메시지 (id 오름차순) */
    List<ChatMessage> findTop100ByFestivalIdAndIdGreaterThanOrderByIdAsc(Long festivalId, Long afterId);
}