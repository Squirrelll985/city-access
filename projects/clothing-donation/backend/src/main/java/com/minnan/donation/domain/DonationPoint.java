package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "donation_point")
@Getter
@Setter
public class DonationPoint {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 128)
  private String name;

  @Column(length = 255)
  private String address;

  @Column(length = 512)
  private String description;

  /** 开放时间说明，如「工作日 10:00-18:00」 */
  @Column(name = "open_time", length = 255)
  private String openTime;

  @Column(nullable = false)
  private Boolean enabled = true;

  @Column(name = "create_time", nullable = false)
  private LocalDateTime createTime = LocalDateTime.now();
}
