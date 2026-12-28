package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.BoothSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BoothSeatRepository extends JpaRepository<BoothSeat, Long> {

    List<BoothSeat> findByFestivalId(Long festivalId);

    Optional<BoothSeat> findByFestivalIdAndSeat(Long festivalId, String seat);

    Optional<BoothSeat> findByBoothId(Long boothId);

    void deleteByBoothId(Long boothId);
}
