package com.minnan.donation.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "notice")
@Getter
@Setter
public class Notice {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 200)
  private String title;

  @Column(nullable = false, columnDefinition = "TEXT")
  private String content;

  @Column(name = "notice_type", length = 32)
  private String noticeType = "ACTIVITY";

  @Column(name = "publisher_id", nullable = false)
  private Long publisherId;

  @Column(name = "publish_time", nullable = false)
  private LocalDateTime publishTime = LocalDateTime.now();
}
