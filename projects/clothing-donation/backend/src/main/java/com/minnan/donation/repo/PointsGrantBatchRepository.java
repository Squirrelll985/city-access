package com.minnan.donation.repo;

import com.minnan.donation.domain.PointsGrantBatch;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointsGrantBatchRepository extends JpaRepository<PointsGrantBatch, Long> {

  boolean existsByRefDonationId(Long refDonationId);

  Optional<PointsGrantBatch> findByRefDonationId(Long refDonationId);

  List<PointsGrantBatch> findByUserIdAndAmountRemainingGreaterThanOrderByExpireAtAsc(
      Long userId, Integer minRemaining);

  List<PointsGrantBatch> findByExpireAtBeforeAndAmountRemainingGreaterThan(
      LocalDateTime before, Integer minRemaining);

  long countByUserId(Long userId);

  long count();

  void deleteByUserId(Long userId);
}
