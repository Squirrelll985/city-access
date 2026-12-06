package com.minnan.donation.service;

import com.minnan.donation.domain.AuditStatus;
import com.minnan.donation.repo.ClothingDonationRepository;
import com.minnan.donation.repo.DestinationRecordRepository;
import com.minnan.donation.repo.DonationFeedbackRepository;
import com.minnan.donation.repo.RecipientDemandRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

  private final ClothingDonationRepository clothingDonationRepository;
  private final RecipientDemandRepository recipientDemandRepository;
  private final DestinationRecordRepository destinationRecordRepository;
  private final DonationFeedbackRepository donationFeedbackRepository;

  public Map<String, Object> buildDashboard() {
    Map<String, Object> root = new LinkedHashMap<>();

    long totalDonations = Optional.ofNullable(clothingDonationRepository.sumAllQuantity()).orElse(0L);
    long pendingAudit =
        Optional.ofNullable(clothingDonationRepository.sumQuantityByAuditStatus(AuditStatus.PENDING))
            .orElse(0L);
    long approved =
        Optional.ofNullable(clothingDonationRepository.sumQuantityByAuditStatus(AuditStatus.APPROVED))
            .orElse(0L);
    long pendingMatchDemands = recipientDemandRepository.countApprovedUnmatchedDemands();
    Double avg = donationFeedbackRepository.averageRating();
    double satisfaction = avg != null && avg > 0 ? Math.round(avg / 5.0 * 1000) / 10.0 : 0.0;

    Map<String, Object> summary = new LinkedHashMap<>();
    summary.put("totalDonations", totalDonations);
    summary.put("pendingAudit", pendingAudit);
    summary.put("approved", approved);
    summary.put("pendingMatchDemands", pendingMatchDemands);
    summary.put("satisfactionRate", satisfaction);
    root.put("summary", summary);

    List<Map<String, Object>> typePie = new ArrayList<>();
    for (Object[] row : clothingDonationRepository.sumQuantityGroupByClothingType()) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("name", row[0] != null ? row[0].toString() : "其他");
      m.put("value", ((Number) row[1]).longValue());
      typePie.add(m);
    }
    root.put("typePie", typePie);

    List<Map<String, Object>> last7 = new ArrayList<>();
    for (int i = 6; i >= 0; i--) {
      LocalDate day = LocalDate.now().minusDays(i);
      LocalDateTime start = day.atStartOfDay();
      LocalDateTime end = day.plusDays(1).atStartOfDay();
      long c = clothingDonationRepository.countByCreateTimeBetween(start, end);
      last7.add(
          Map.of(
              "label",
              (i == 0 ? "今天" : i + "天前"),
              "date",
              day.toString(),
              "count",
              c));
    }
    root.put("last7Days", last7);

    List<Map<String, Object>> last30 = new ArrayList<>();
    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
    for (int i = 29; i >= 0; i--) {
      LocalDate day = LocalDate.now().minusDays(i);
      long c =
          clothingDonationRepository.countByCreateTimeBetween(
              day.atStartOfDay(), day.plusDays(1).atStartOfDay());
      last30.add(Map.of("label", day.format(fmt), "count", c));
    }
    root.put("last30Days", last30);

    LocalDateTime sinceYear = LocalDate.now().minusMonths(11).withDayOfMonth(1).atStartOfDay();
    List<Object[]> monthly = destinationRecordRepository.countGroupedByMonthSince(sinceYear);
    List<Map<String, Object>> months = new ArrayList<>();
    for (Object[] row : monthly) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("month", row[0] != null ? row[0].toString() : "");
      m.put("count", ((Number) row[1]).longValue());
      months.add(m);
    }
    root.put("dest12Months", months);

    return root;
  }
}
