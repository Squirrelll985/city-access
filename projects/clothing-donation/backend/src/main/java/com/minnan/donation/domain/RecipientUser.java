package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 受赠机构账号（含机构名称） */
@Entity
@Table(name = "recipient_user")
@Getter
@Setter
public class RecipientUser {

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

  @Column(name = "org_name", length = 128)
  private String orgName;

  @Column(length = 64)
  private String nickname;

  @Column(length = 8)
  private String gender;

  @Column(name = "avatar_url", length = 512)
  private String avatarUrl;

  @Column(nullable = false)
  private Integer status = 1;

  @Column(name = "create_time", nullable = false)
  private LocalDateTime createTime = LocalDateTime.now();

  @Column(name = "update_time")
  private LocalDateTime updateTime;
}
