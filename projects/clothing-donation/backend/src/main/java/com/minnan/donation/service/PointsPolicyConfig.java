package com.minnan.donation.service;

import com.minnan.donation.repo.SysSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PointsPolicyConfig {

  private final SysSettingRepository sysSettingRepository;

  public int getValidityMonths() {
    return parseIntKey("pointsValidityMonths", 12);
  }

  public int getRemindDaysBefore() {
    return parseIntKey("pointsRemindDaysBefore", 30);
  }

  public boolean isExpiryEnabled() {
    return sysSettingRepository
        .findBySettingKey("pointsExpiryEnabled")
        .map(s -> Boolean.parseBoolean(s.getSettingValue()))
        .orElse(true);
  }

  private int parseIntKey(String key, int defaultVal) {
    return sysSettingRepository
        .findBySettingKey(key)
        .map(
            s -> {
              try {
                return Integer.parseInt(s.getSettingValue().trim());
              } catch (NumberFormatException e) {
                return defaultVal;
              }
            })
        .orElse(defaultVal);
  }
}
