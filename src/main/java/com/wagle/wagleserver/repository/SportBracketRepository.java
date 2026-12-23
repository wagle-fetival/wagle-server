package com.wagle.wagleserver.repository;

import com.wagle.wagleserver.entity.SportBracket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SportBracketRepository extends JpaRepository<SportBracket, Long> {

    List<SportBracket> findByFestivalIdOrderByIdAsc(Long festivalId);

    Optional<SportBracket> findByIdAndFestivalId(Long id, Long festivalId);
}
