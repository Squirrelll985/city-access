package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "redeem_item")
@Getter
@Setter
public class RedeemItem {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 128)
  private String name;

  @Column(length = 512)
  private String description;

  @Column(name = "cost_points", nullable = false)
  private Integer costPoints;

  /** null 表示不限库存 */
  @Column
  private Integer stock;

  @Column(nullable = false)
  private boolean enabled = true;

  @Column(name = "sort_order")
  private Integer sortOrder = 0;

  /** 礼品展示图，可为 /uploads/... 或外链 */
  @Column(name = "image_url", length = 1024)
  private String imageUrl;

  @Column(name = "create_time", nullable = false)
  private LocalDateTime createTime = LocalDateTime.now();
}
