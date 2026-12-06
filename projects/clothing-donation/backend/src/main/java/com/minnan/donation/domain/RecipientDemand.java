package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "recipient_demand")
@Getter
@Setter
public class RecipientDemand {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "recipient_user_id", nullable = false)
  private Long recipientUserId;

  @Column(name = "clothing_type", nullable = false, length = 64)
  private String clothingType;

  @Column(nullable = false)
  private Integer quantity;

  @Column(name = "target_group", nullable = false, length = 64)
  private String targetGroup;

  @Column(name = "receive_address", nullable = false, length = 255)
  private String receiveAddress;

  @Column(length = 512)
  private String remark;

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
