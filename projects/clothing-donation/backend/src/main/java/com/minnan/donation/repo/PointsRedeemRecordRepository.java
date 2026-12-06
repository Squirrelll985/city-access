package com.minnan.donation.repo;

import com.minnan.donation.domain.PointsRedeemRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointsRedeemRecordRepository extends JpaRepository<PointsRedeemRecord, Long> {

  List<PointsRedeemRecord> findByUserIdOrderByCreateTimeDesc(Long userId);

  List<PointsRedeemRecord> findAllByOrderByCreateTimeDesc();
}
