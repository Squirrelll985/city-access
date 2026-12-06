package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "destination_record")
@Getter
@Setter
public class DestinationRecord {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "donation_id", nullable = false)
  private Long donationId;

  @Column(nullable = false, length = 64)
  private String stage;

  @Column(name = "location_info", length = 255)
  private String locationInfo;

  @Column(length = 512)
  private String description;

  @Column(name = "record_time", nullable = false)
  private LocalDateTime recordTime = LocalDateTime.now();

  @Column(name = "operator_id")
  private Long operatorId;
}
