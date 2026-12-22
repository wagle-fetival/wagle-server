package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    /** 삭제되지 않은 부스가 이 카테고리를 쓰는지 */
    @Query("""
            select count(b) > 0 from Booth b
            where b.categoryId = :categoryId and (b.isDeleted = false or b.isDeleted is null)
            """)
    boolean isUsedByBooth(@Param("categoryId") Long categoryId);
}