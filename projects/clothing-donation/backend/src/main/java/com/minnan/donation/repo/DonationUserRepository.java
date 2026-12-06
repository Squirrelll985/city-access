package com.minnan.donation.repo;

import com.minnan.donation.domain.DonationUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonationUserRepository extends JpaRepository<DonationUser, Long> {
  Optional<DonationUser> findByUsername(String username);
}
