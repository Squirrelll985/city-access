package com.minnan.donation.repo;

import com.minnan.donation.domain.PointsLedger;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointsLedgerRepository extends JpaRepository<PointsLedger, Long> {

  boolean existsByRefDonationId(Long refDonationId);

  List<PointsLedger> findByRefDonationId(Long refDonationId);

  List<PointsLedger> findByUserIdOrderByCreateTimeDesc(Long userId);

  List<PointsLedger> findByUserIdOrderByCreateTimeAsc(Long userId);
}
