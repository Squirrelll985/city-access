package com.minnan.donation.repo;

import com.minnan.donation.domain.DonationPoint;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonationPointRepository extends JpaRepository<DonationPoint, Long> {
  List<DonationPoint> findByEnabledTrueOrderByIdAsc();
}
