package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.SchoolEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SchoolEventRepository extends JpaRepository<SchoolEvent, Long> {

    /** 시작일이 빠른 순. host가 null이면 전체 */
    @Query("""
            select e from SchoolEvent e
            where (:host is null or e.host = :host)
            order by e.startDate asc, e.id asc
            """)
    List<SchoolEvent> search(@Param("host") String host);
}
