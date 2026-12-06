package com.minnan.donation.repo;

import com.minnan.donation.domain.DonationMatch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonationMatchRepository extends JpaRepository<DonationMatch, Long> {
  Optional<DonationMatch> findByDonationId(Long donationId);

  List<DonationMatch> findByDemandId(Long demandId);
}
