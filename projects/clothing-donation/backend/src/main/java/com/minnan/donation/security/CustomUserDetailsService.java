package com.minnan.donation.security;

import com.minnan.donation.repo.AdminUserRepository;
import com.minnan.donation.repo.DonationUserRepository;
import com.minnan.donation.repo.RecipientUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

  private final AdminUserRepository adminUserRepository;
  private final DonationUserRepository donationUserRepository;
  private final RecipientUserRepository recipientUserRepository;

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    return adminUserRepository
        .findByUsername(username)
        .map(UserPrincipal::fromAdmin)
        .or(
            () ->
                donationUserRepository
                    .findByUsername(username)
                    .map(UserPrincipal::fromDonation))
        .or(
            () ->
                recipientUserRepository
                    .findByUsername(username)
                    .map(UserPrincipal::fromRecipient))
        .orElseThrow(() -> new UsernameNotFoundException("用户不存在"));
  }
}
