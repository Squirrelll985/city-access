package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "donation_feedback")
@Getter
@Setter
public class DonationFeedback {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  /** 反馈人所属账号类型（与 user_id 联合唯一标识作者，避免跨表 id 重复歧义） */
  @Enumerated(EnumType.STRING)
  @Column(name = "author_role", nullable = false, length = 16)
  private UserRole authorRole = UserRole.USER;

  @Column(name = "donation_id")
  private Long donationId;

  @Column(length = 128)
  private String title;

  @Column(nullable = false, columnDefinition = "TEXT")
  private String content;

  @Column(name = "image_url", length = 512)
  private String imageUrl;

  /** 1-5 星，可为空 */
  @Column(name = "rating")
  private Integer rating;

  @Column(name = "admin_reply", columnDefinition = "TEXT")
  private String adminReply;

  @Column(name = "admin_id")
  private Long adminId;

  @Column(name = "reply_time")
  private LocalDateTime replyTime;

  @Column(name = "create_time", nullable = false)
  private LocalDateTime createTime = LocalDateTime.now();
}
