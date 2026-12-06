package com.minnan.donation.repo;

import com.minnan.donation.domain.RecipientUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipientUserRepository extends JpaRepository<RecipientUser, Long> {
  Optional<RecipientUser> findByUsername(String username);
}
