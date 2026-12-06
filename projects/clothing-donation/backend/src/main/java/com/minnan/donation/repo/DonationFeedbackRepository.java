package com.minnan.donation.repo;

import com.minnan.donation.domain.DonationFeedback;
import com.minnan.donation.domain.UserRole;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DonationFeedbackRepository extends JpaRepository<DonationFeedback, Long> {

  List<DonationFeedback> findAllByOrderByCreateTimeDesc();

  List<DonationFeedback> findByDonationId(Long donationId);

  List<DonationFeedback> findByUserIdAndAuthorRoleOrderByCreateTimeDesc(Long userId, UserRole authorRole);

  @Query("select avg(f.rating) from DonationFeedback f where f.rating is not null")
  Double averageRating();
}
