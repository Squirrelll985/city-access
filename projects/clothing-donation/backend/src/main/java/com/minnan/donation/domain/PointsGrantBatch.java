package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 捐赠发放积分的批次，用于有效期与 FIFO 扣减；同一捐赠单对应一批 */
@Entity
@Table(name = "points_grant_batch")
@Getter
@Setter
public class PointsGrantBatch {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  /** 对应捐赠单；人工调账批次可为 null */
  @Column(name = "ref_donation_id", unique = true)
  private Long refDonationId;

  @Column(name = "amount_remaining", nullable = false)
  private Integer amountRemaining;

  @Column(name = "expire_at", nullable = false)
  private LocalDateTime expireAt;

  @Column(name = "create_time", nullable = false)
  private LocalDateTime createTime = LocalDateTime.now();
}
