package com.minnan.donation.security;

import com.minnan.donation.domain.AdminUser;
import com.minnan.donation.domain.DonationUser;
import com.minnan.donation.domain.RecipientUser;
import com.minnan.donation.domain.UserRole;
import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
public class UserPrincipal implements UserDetails {

  private final Long id;
  private final String username;
  private final String password;
  private final UserRole role;
  private final Integer status;
  private final Collection<? extends GrantedAuthority> authorities;

  public UserPrincipal(
      Long id,
      String username,
      String password,
      UserRole role,
      Integer status,
      Collection<? extends GrantedAuthority> authorities) {
    this.id = id;
    this.username = username;
    this.password = password;
    this.role = role;
    this.status = status;
    this.authorities = authorities;
  }

  public static UserPrincipal fromAdmin(AdminUser u) {
    var auth =
        List.<GrantedAuthority>of(new SimpleGrantedAuthority("ROLE_" + UserRole.ADMIN.name()));
    return new UserPrincipal(
        u.getId(), u.getUsername(), u.getPasswordHash(), UserRole.ADMIN, u.getStatus(), auth);
  }

  public static UserPrincipal fromDonation(DonationUser u) {
    var auth = List.<GrantedAuthority>of(new SimpleGrantedAuthority("ROLE_" + UserRole.USER.name()));
    return new UserPrincipal(
        u.getId(), u.getUsername(), u.getPasswordHash(), UserRole.USER, u.getStatus(), auth);
  }

  public static UserPrincipal fromRecipient(RecipientUser u) {
    var auth =
        List.<GrantedAuthority>of(new SimpleGrantedAuthority("ROLE_" + UserRole.RECIPIENT.name()));
    return new UserPrincipal(
        u.getId(),
        u.getUsername(),
        u.getPasswordHash(),
        UserRole.RECIPIENT,
        u.getStatus(),
        auth);
  }

  @Override
  public boolean isAccountNonLocked() {
    return status != null && status == 1;
  }

  @Override
  public boolean isEnabled() {
    return isAccountNonLocked();
  }

  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }
}
