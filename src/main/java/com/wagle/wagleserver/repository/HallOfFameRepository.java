package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.HallOfFame;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HallOfFameRepository extends JpaRepository<HallOfFame, Long> {

    /** 최신 연도, 높은 순위(1위)부터. 각 조건은 null이면 무시한다 */
    @Query("""
            select h from HallOfFame h
            where (:year is null or h.year = :year)
              and (:festivalId is null or h.festivalId = :festivalId)
            order by h.year desc, h.ranking asc, h.id asc
            """)
    List<HallOfFame> search(@Param("year") Integer year, @Param("festivalId") Long festivalId);

    boolean existsByFestivalId(Long festivalId);
}
