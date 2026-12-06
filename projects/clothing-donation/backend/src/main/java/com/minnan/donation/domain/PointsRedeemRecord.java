package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "points_redeem_record")
@Getter
@Setter
public class PointsRedeemRecord {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "item_id", nullable = false)
  private Long itemId;

  @Column(name = "points_spent", nullable = false)
  private Integer pointsSpent;

  @Column(nullable = false, length = 32)
  private String status = "COMPLETED";

  @Column(name = "create_time", nullable = false)
  private LocalDateTime createTime = LocalDateTime.now();
}
