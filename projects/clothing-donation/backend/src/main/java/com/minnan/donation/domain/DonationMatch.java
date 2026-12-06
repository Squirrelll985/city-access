package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "donation_match")
@Getter
@Setter
public class DonationMatch {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "donation_id", nullable = false, unique = true)
  private Long donationId;

  @Column(name = "demand_id", nullable = false)
  private Long demandId;

  @Enumerated(EnumType.STRING)
  @Column(name = "match_status", nullable = false, length = 32)
  private MatchStatus matchStatus = MatchStatus.PENDING;

  @Column(name = "admin_id")
  private Long adminId;

  @Column(name = "match_time", nullable = false)
  private LocalDateTime matchTime = LocalDateTime.now();

  @Column(length = 512)
  private String remark;
}
