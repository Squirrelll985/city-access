package com.minnan.donation.config;

import com.minnan.donation.service.PointsService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PointsExpiryScheduler {

  private final PointsService pointsService;

  /** 每日凌晨 2 点处理到期积分批次 */
  @Scheduled(cron = "0 0 2 * * ?")
  public void expirePoints() {
    pointsService.expireDueBatches();
  }
}
