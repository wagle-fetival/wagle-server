package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.Festival;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FestivalRepository extends JpaRepository<Festival, Long> {

    /**
     * 축제 검색 (등록 순). 각 조건은 null이면 무시한다.
     * namePattern: 축제 이름에 대한 LIKE 패턴 (예: "%체육대회%", 대소문자 무시, '!' 로 이스케이프)
     */
    @Query("""
            select f from Festival f
            where (:namePattern is null or lower(f.name) like :namePattern escape '!')
              and (:year is null or f.year = :year)
            order by f.id
            """)
    List<Festival> search(@Param("namePattern") String namePattern, @Param("year") Integer year);
}