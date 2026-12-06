package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 捐赠端注册用户（无机构字段） */
@Entity
@Table(name = "donation_user")
@Getter
@Setter
public class DonationUser {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  private String username;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @Column(name = "real_name", length = 64)
  private String realName;

  @Column(length = 32)
  private String phone;

  @Column(length = 128)
  private String email;

  @Column(length = 64)
  private String nickname;

  @Column(length = 8)
  private String gender;

  @Column(name = "avatar_url", length = 512)
  private String avatarUrl;

  @Column(nullable = false)
  private Integer status = 1;

  @Column(name = "points_balance")
  private Integer pointsBalance = 0;

  @Column(name = "create_time", nullable = false)
  private LocalDateTime createTime = LocalDateTime.now();

  @Column(name = "update_time")
  private LocalDateTime updateTime;
}
