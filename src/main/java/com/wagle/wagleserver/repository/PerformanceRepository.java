package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.Performance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PerformanceRepository extends JpaRepository<Performance, Long> {

    List<Performance> findByFestivalId(Long festivalId);
}