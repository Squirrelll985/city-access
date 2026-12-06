package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "receipt_feedback")
@Getter
@Setter
public class ReceiptFeedback {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "match_id", nullable = false, unique = true)
  private Long matchId;

  @Column(name = "actual_quantity", nullable = false)
  private Integer actualQuantity;

  @Column(name = "condition_feedback", length = 512)
  private String conditionFeedback;

  @Column(name = "recipient_user_id", nullable = false)
  private Long recipientUserId;

  @Column(name = "submit_time", nullable = false)
  private LocalDateTime submitTime = LocalDateTime.now();
}
