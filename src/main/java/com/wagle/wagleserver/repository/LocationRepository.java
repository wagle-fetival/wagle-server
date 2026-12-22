package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface LocationRepository extends JpaRepository<Location, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    /** 삭제되지 않은 부스가 이 위치를 쓰는지 */
    @Query("""
            select count(b) > 0 from Booth b
            where b.locationId = :locationId and (b.isDeleted = false or b.isDeleted is null)
            """)
    boolean isUsedByBooth(@Param("locationId") Long locationId);

    /** 공연이 이 위치를 쓰는지 */
    @Query("select count(p) > 0 from Performance p where p.locationId = :locationId")
    boolean isUsedByPerformance(@Param("locationId") Long locationId);
}