package com.minnan.donation.web;

import com.minnan.donation.domain.AdminUser;
import com.minnan.donation.domain.DonationUser;
import com.minnan.donation.domain.RecipientUser;
import com.minnan.donation.domain.UserRole;
import com.minnan.donation.repo.AdminUserRepository;
import com.minnan.donation.repo.DonationUserRepository;
import com.minnan.donation.repo.RecipientUserRepository;
import com.minnan.donation.security.JwtService;
import com.minnan.donation.security.UserPrincipal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthenticationManager authenticationManager;
  private final AdminUserRepository adminUserRepository;
  private final DonationUserRepository donationUserRepository;
  private final RecipientUserRepository recipientUserRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  public record LoginRequest(
      @NotBlank String username, @NotBlank String password) {}

  public record RegisterRequest(
      @NotBlank String username,
      @NotBlank String password,
      @NotNull UserRole role,
      String realName,
      String phone,
      String email,
      String orgName) {}

  private boolean usernameTaken(String username) {
    return adminUserRepository.findByUsername(username).isPresent()
        || donationUserRepository.findByUsername(username).isPresent()
        || recipientUserRepository.findByUsername(username).isPresent();
  }

  @PostMapping("/login")
  public ApiResponse<Map<String, Object>> login(@RequestBody LoginRequest req) {
    authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(req.username(), req.password()));

    return adminUserRepository
        .findByUsername(req.username())
        .map(this::loginResponseAdmin)
        .or(
            () ->
                donationUserRepository
                    .findByUsername(req.username())
                    .map(this::loginResponseDonation))
        .or(
            () ->
                recipientUserRepository
                    .findByUsername(req.username())
                    .map(this::loginResponseRecipient))
        .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
  }

  private ApiResponse<Map<String, Object>> loginResponseAdmin(AdminUser u) {
    if (u.getStatus() == null || u.getStatus() != 1) {
      throw new IllegalArgumentException("账号已禁用");
    }
    String token = jwtService.createToken(u.getUsername(), u.getId(), UserRole.ADMIN.name());
    return ApiResponse.success(
        Map.of(
            "token",
            token,
            "user",
            Map.of(
                "id",
                u.getId(),
                "username",
                u.getUsername(),
                "role",
                UserRole.ADMIN.name(),
                "realName",
                u.getRealName() != null ? u.getRealName() : "",
                "nickname",
                u.getNickname() != null ? u.getNickname() : "",
                "orgName",
                "",
                "avatarUrl",
                u.getAvatarUrl() != null ? u.getAvatarUrl() : "",
                "pointsBalance",
                0)));
  }

  private ApiResponse<Map<String, Object>> loginResponseDonation(DonationUser u) {
    if (u.getStatus() == null || u.getStatus() != 1) {
      throw new IllegalArgumentException("账号已禁用");
    }
    String token = jwtService.createToken(u.getUsername(), u.getId(), UserRole.USER.name());
    int pts = u.getPointsBalance() != null ? u.getPointsBalance() : 0;
    return ApiResponse.success(
        Map.of(
            "token",
            token,
            "user",
            Map.of(
                "id",
                u.getId(),
                "username",
                u.getUsername(),
                "role",
                UserRole.USER.name(),
                "realName",
                u.getRealName() != null ? u.getRealName() : "",
                "nickname",
                u.getNickname() != null ? u.getNickname() : "",
                "orgName",
                "",
                "avatarUrl",
                u.getAvatarUrl() != null ? u.getAvatarUrl() : "",
                "pointsBalance",
                pts)));
  }

  private ApiResponse<Map<String, Object>> loginResponseRecipient(RecipientUser u) {
    if (u.getStatus() == null || u.getStatus() != 1) {
      throw new IllegalArgumentException("账号已禁用");
    }
    String token =
        jwtService.createToken(u.getUsername(), u.getId(), UserRole.RECIPIENT.name());
    return ApiResponse.success(
        Map.of(
            "token",
            token,
            "user",
            Map.of(
                "id",
                u.getId(),
                "username",
                u.getUsername(),
                "role",
                UserRole.RECIPIENT.name(),
                "realName",
                u.getRealName() != null ? u.getRealName() : "",
                "nickname",
                u.getNickname() != null ? u.getNickname() : "",
                "orgName",
                u.getOrgName() != null ? u.getOrgName() : "",
                "avatarUrl",
                u.getAvatarUrl() != null ? u.getAvatarUrl() : "",
                "pointsBalance",
                0)));
  }

  @PostMapping("/register")
  public ApiResponse<Void> register(@RequestBody RegisterRequest req) {
    if (req.role() == UserRole.ADMIN) {
      throw new IllegalArgumentException("不允许自助注册管理员");
    }
    if (usernameTaken(req.username())) {
      throw new IllegalArgumentException("用户名已存在");
    }
    if (req.role() == UserRole.USER) {
      DonationUser u = new DonationUser();
      u.setUsername(req.username());
      u.setPasswordHash(passwordEncoder.encode(req.password()));
      u.setRealName(req.realName());
      u.setPhone(req.phone());
      u.setEmail(req.email());
      u.setStatus(1);
      u.setPointsBalance(0);
      donationUserRepository.save(u);
    } else if (req.role() == UserRole.RECIPIENT) {
      RecipientUser u = new RecipientUser();
      u.setUsername(req.username());
      u.setPasswordHash(passwordEncoder.encode(req.password()));
      u.setRealName(req.realName());
      u.setPhone(req.phone());
      u.setEmail(req.email());
      u.setOrgName(req.orgName());
      u.setStatus(1);
      recipientUserRepository.save(u);
    } else {
      throw new IllegalArgumentException("不支持的注册类型");
    }
    return ApiResponse.success();
  }

  @GetMapping("/me")
  public ApiResponse<Map<String, Object>> me() {
    UserPrincipal p = SecurityUtils.currentUser();
    return switch (p.getRole()) {
      case ADMIN -> {
        AdminUser u =
            adminUserRepository.findById(p.getId()).orElseThrow(() -> errNoUser());
        yield ApiResponse.success(meMapAdmin(u));
      }
      case USER -> {
        DonationUser u =
            donationUserRepository.findById(p.getId()).orElseThrow(() -> errNoUser());
        yield ApiResponse.success(meMapDonation(u));
      }
      case RECIPIENT -> {
        RecipientUser u =
            recipientUserRepository.findById(p.getId()).orElseThrow(() -> errNoUser());
        yield ApiResponse.success(meMapRecipient(u));
      }
    };
  }

  private static IllegalArgumentException errNoUser() {
    return new IllegalArgumentException("用户不存在");
  }

  private Map<String, Object> meMapAdmin(AdminUser u) {
    Map<String, Object> m = new HashMap<>();
    m.put("id", u.getId());
    m.put("username", u.getUsername());
    m.put("role", UserRole.ADMIN.name());
    m.put("realName", u.getRealName() != null ? u.getRealName() : "");
    m.put("nickname", u.getNickname() != null ? u.getNickname() : "");
    m.put("phone", u.getPhone() != null ? u.getPhone() : "");
    m.put("email", u.getEmail() != null ? u.getEmail() : "");
    m.put("gender", u.getGender() != null ? u.getGender() : "");
    m.put("orgName", "");
    m.put("avatarUrl", u.getAvatarUrl() != null ? u.getAvatarUrl() : "");
    m.put("pointsBalance", 0);
    return m;
  }

  private Map<String, Object> meMapDonation(DonationUser u) {
    int pts = u.getPointsBalance() != null ? u.getPointsBalance() : 0;
    Map<String, Object> m = new HashMap<>();
    m.put("id", u.getId());
    m.put("username", u.getUsername());
    m.put("role", UserRole.USER.name());
    m.put("realName", u.getRealName() != null ? u.getRealName() : "");
    m.put("nickname", u.getNickname() != null ? u.getNickname() : "");
    m.put("phone", u.getPhone() != null ? u.getPhone() : "");
    m.put("email", u.getEmail() != null ? u.getEmail() : "");
    m.put("gender", u.getGender() != null ? u.getGender() : "");
    m.put("orgName", "");
    m.put("avatarUrl", u.getAvatarUrl() != null ? u.getAvatarUrl() : "");
    m.put("pointsBalance", pts);
    return m;
  }

  private Map<String, Object> meMapRecipient(RecipientUser u) {
    Map<String, Object> m = new HashMap<>();
    m.put("id", u.getId());
    m.put("username", u.getUsername());
    m.put("role", UserRole.RECIPIENT.name());
    m.put("realName", u.getRealName() != null ? u.getRealName() : "");
    m.put("nickname", u.getNickname() != null ? u.getNickname() : "");
    m.put("phone", u.getPhone() != null ? u.getPhone() : "");
    m.put("email", u.getEmail() != null ? u.getEmail() : "");
    m.put("gender", u.getGender() != null ? u.getGender() : "");
    m.put("orgName", u.getOrgName() != null ? u.getOrgName() : "");
    m.put("avatarUrl", u.getAvatarUrl() != null ? u.getAvatarUrl() : "");
    m.put("pointsBalance", 0);
    return m;
  }

  public record ProfilePatch(
      String realName, String nickname, String phone, String email, String gender, String avatarUrl) {}

  public record ChangePasswordBody(
      @NotBlank String oldPassword, @NotBlank String newPassword, @NotBlank String confirmPassword) {}

  @PatchMapping("/profile")
  public ApiResponse<Map<String, Object>> patchProfile(@RequestBody ProfilePatch body) {
    UserPrincipal p = SecurityUtils.currentUser();
    java.time.LocalDateTime now = java.time.LocalDateTime.now();
    return switch (p.getRole()) {
      case ADMIN -> {
        AdminUser u =
            adminUserRepository.findById(p.getId()).orElseThrow(AuthController::errNoUser);
        if (body.realName() != null) u.setRealName(body.realName());
        if (body.nickname() != null) u.setNickname(body.nickname());
        if (body.phone() != null) u.setPhone(body.phone());
        if (body.email() != null) u.setEmail(body.email());
        if (body.gender() != null) u.setGender(body.gender());
        if (body.avatarUrl() != null) u.setAvatarUrl(body.avatarUrl());
        u.setUpdateTime(now);
        adminUserRepository.save(u);
        yield me();
      }
      case USER -> {
        DonationUser u =
            donationUserRepository.findById(p.getId()).orElseThrow(AuthController::errNoUser);
        if (body.realName() != null) u.setRealName(body.realName());
        if (body.nickname() != null) u.setNickname(body.nickname());
        if (body.phone() != null) u.setPhone(body.phone());
        if (body.email() != null) u.setEmail(body.email());
        if (body.gender() != null) u.setGender(body.gender());
        if (body.avatarUrl() != null) u.setAvatarUrl(body.avatarUrl());
        u.setUpdateTime(now);
        donationUserRepository.save(u);
        yield me();
      }
      case RECIPIENT -> {
        RecipientUser u =
            recipientUserRepository.findById(p.getId()).orElseThrow(AuthController::errNoUser);
        if (body.realName() != null) u.setRealName(body.realName());
        if (body.nickname() != null) u.setNickname(body.nickname());
        if (body.phone() != null) u.setPhone(body.phone());
        if (body.email() != null) u.setEmail(body.email());
        if (body.gender() != null) u.setGender(body.gender());
        if (body.avatarUrl() != null) u.setAvatarUrl(body.avatarUrl());
        u.setUpdateTime(now);
        recipientUserRepository.save(u);
        yield me();
      }
    };
  }

  @PostMapping("/password")
  public ApiResponse<Void> changePassword(@RequestBody ChangePasswordBody body) {
    UserPrincipal p = SecurityUtils.currentUser();
    if (!body.newPassword().equals(body.confirmPassword())) {
      throw new IllegalArgumentException("两次输入的新密码不一致");
    }
    if (body.newPassword().length() < 6) {
      throw new IllegalArgumentException("新密码至少 6 位");
    }
    java.time.LocalDateTime now = java.time.LocalDateTime.now();
    return switch (p.getRole()) {
      case ADMIN -> {
        AdminUser u =
            adminUserRepository.findById(p.getId()).orElseThrow(AuthController::errNoUser);
        if (!passwordEncoder.matches(body.oldPassword(), u.getPasswordHash())) {
          throw new IllegalArgumentException("旧密码不正确");
        }
        if (passwordEncoder.matches(body.newPassword(), u.getPasswordHash())) {
          throw new IllegalArgumentException("新密码不能与旧密码相同");
        }
        u.setPasswordHash(passwordEncoder.encode(body.newPassword()));
        u.setUpdateTime(now);
        adminUserRepository.save(u);
        yield ApiResponse.success();
      }
      case USER -> {
        DonationUser u =
            donationUserRepository.findById(p.getId()).orElseThrow(AuthController::errNoUser);
        if (!passwordEncoder.matches(body.oldPassword(), u.getPasswordHash())) {
          throw new IllegalArgumentException("旧密码不正确");
        }
        if (passwordEncoder.matches(body.newPassword(), u.getPasswordHash())) {
          throw new IllegalArgumentException("新密码不能与旧密码相同");
        }
        u.setPasswordHash(passwordEncoder.encode(body.newPassword()));
        u.setUpdateTime(now);
        donationUserRepository.save(u);
        yield ApiResponse.success();
      }
      case RECIPIENT -> {
        RecipientUser u =
            recipientUserRepository.findById(p.getId()).orElseThrow(AuthController::errNoUser);
        if (!passwordEncoder.matches(body.oldPassword(), u.getPasswordHash())) {
          throw new IllegalArgumentException("旧密码不正确");
        }
        if (passwordEncoder.matches(body.newPassword(), u.getPasswordHash())) {
          throw new IllegalArgumentException("新密码不能与旧密码相同");
        }
        u.setPasswordHash(passwordEncoder.encode(body.newPassword()));
        u.setUpdateTime(now);
        recipientUserRepository.save(u);
        yield ApiResponse.success();
      }
    };
  }
}
