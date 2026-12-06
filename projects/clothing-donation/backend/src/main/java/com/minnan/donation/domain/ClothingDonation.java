package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "clothing_donation")
@Getter
@Setter
public class ClothingDonation {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "donor_user_id", nullable = false)
  private Long donorUserId;

  @Column(name = "point_id", nullable = false)
  private Long pointId;

  @Column(name = "clothing_type", nullable = false, length = 64)
  private String clothingType;

  @Column(nullable = false)
  private Integer quantity;

  @Column(name = "item_condition", nullable = false, length = 32)
  private String itemCondition;

  @Column(length = 512)
  private String remark;

  @Column(name = "photo_urls", columnDefinition = "TEXT")
  private String photoUrls;

  @Enumerated(EnumType.STRING)
  @Column(name = "audit_status", nullable = false, length = 32)
  private AuditStatus auditStatus = AuditStatus.PENDING;

  @Column(name = "audit_remark", length = 512)
  private String auditRemark;

  @Column(name = "auditor_id")
  private Long auditorId;

  @Column(name = "audit_time")
  private LocalDateTime auditTime;

  @Column(name = "create_time", nullable = false)
  private LocalDateTime createTime = LocalDateTime.now();
}
