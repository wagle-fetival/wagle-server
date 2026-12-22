package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.Booth;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BoothRepository extends JpaRepository<Booth, Long> {

    /**
     * 삭제되지 않은 부스 검색. 각 조건은 null이면 무시한다.
     * keywordPattern: 부스 이름 또는 카테고리 이름에 대한 LIKE 패턴 (예: "%떡볶이%", 대소문자 무시, '!' 로 이스케이프)
     */
    @Query("""
            select b from Booth b
            where (b.isDeleted = false or b.isDeleted is null)
              and (:festivalId is null or b.festivalId = :festivalId)
              and (:categoryId is null or b.categoryId = :categoryId)
              and (:grade is null or b.grade = :grade)
              and (:keywordPattern is null
                   or lower(b.name) like :keywordPattern escape '!'
                   or b.categoryId in (select c.id from Category c
                                       where lower(c.name) like :keywordPattern escape '!'))
            order by b.boothId
            """)
    List<Booth> search(@Param("festivalId") Long festivalId,
                       @Param("categoryId") Long categoryId,
                       @Param("grade") Integer grade,
                       @Param("keywordPattern") String keywordPattern);
}