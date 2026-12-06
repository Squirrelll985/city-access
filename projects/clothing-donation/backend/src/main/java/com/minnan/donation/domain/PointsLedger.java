package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "points_ledger")
@Getter
@Setter
public class PointsLedger {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  /** 正数为增加，负数为扣减 */
  @Column(nullable = false)
  private Integer delta;

  @Column(nullable = false, length = 64)
  private String reason;

  @Column(name = "ref_donation_id")
  private Long refDonationId;

  @Column(name = "ref_item_id")
  private Long refItemId;

  @Column(name = "create_time", nullable = false)
  private LocalDateTime createTime = LocalDateTime.now();
}
