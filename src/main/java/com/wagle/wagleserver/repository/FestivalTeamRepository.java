package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.FestivalTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FestivalTeamRepository extends JpaRepository<FestivalTeam, Long> {

    /**
     * 축제의 참가 팀 검색 (등록 순). keywordPattern이 null이면 전체.
     * keywordPattern: 팀 이름 또는 소개에 대한 LIKE 패턴 (예: "%와글%", 대소문자 무시, '!' 로 이스케이프)
     */
    @Query("""
            select t from FestivalTeam t
            where t.festivalId = :festivalId
              and (:keywordPattern is null
                   or lower(t.name) like :keywordPattern escape '!'
                   or lower(t.description) like :keywordPattern escape '!')
            order by t.id
            """)
    List<FestivalTeam> search(@Param("festivalId") Long festivalId, @Param("keywordPattern") String keywordPattern);

    Optional<FestivalTeam> findByIdAndFestivalId(Long id, Long festivalId);
}
