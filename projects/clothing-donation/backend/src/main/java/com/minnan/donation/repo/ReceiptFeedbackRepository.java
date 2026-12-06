package com.minnan.donation.repo;

import com.minnan.donation.domain.ReceiptFeedback;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceiptFeedbackRepository extends JpaRepository<ReceiptFeedback, Long> {
  Optional<ReceiptFeedback> findByMatchId(Long matchId);
}
