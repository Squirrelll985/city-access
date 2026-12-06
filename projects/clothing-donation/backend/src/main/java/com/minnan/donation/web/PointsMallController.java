package com.minnan.donation.web;

import com.minnan.donation.domain.PointsLedger;
import com.minnan.donation.domain.PointsRedeemRecord;
import com.minnan.donation.domain.RedeemItem;
import com.minnan.donation.domain.DonationUser;
import com.minnan.donation.repo.*;
import com.minnan.donation.security.UserPrincipal;
import com.minnan.donation.service.PointsPolicyConfig;
import com.minnan.donation.service.PointsService;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/points")
@RequiredArgsConstructor
public class PointsMallController {

  private final RedeemItemRepository redeemItemRepository;
  private final PointsLedgerRepository pointsLedgerRepository;
  private final PointsRedeemRecordRepository pointsRedeemRecordRepository;
  private final DonationUserRepository donationUserRepository;
  private final PointsService pointsService;
  private final PointsPolicyConfig pointsPolicyConfig;

  /** 积分商城上架列表（仅用户可参与兑换） */
  @GetMapping("/catalog")
  @PreAuthorize("hasRole('USER')")
  public ApiResponse<List<RedeemItem>> catalog() {
    return ApiResponse.success(redeemItemRepository.findByEnabledTrueOrderBySortOrderAscIdAsc());
  }

  @GetMapping("/mine")
  @PreAuthorize("hasRole('USER')")
  public ApiResponse<Map<String, Object>> mine() {
    UserPrincipal p = SecurityUtils.currentUser();
    DonationUser u = donationUserRepository.findById(p.getId()).orElseThrow();
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("pointsBalance", u.getPointsBalance() != null ? u.getPointsBalance() : 0);
    m.put("pointsPerItem", PointsService.POINTS_PER_CLOTHING_ITEM);
    m.put("pointsValidityMonths", pointsPolicyConfig.getValidityMonths());
    List<Map<String, Object>> ledgers = new ArrayList<>();
    for (PointsLedger l : pointsLedgerRepository.findByUserIdOrderByCreateTimeDesc(p.getId())) {
      if (ledgers.size() >= 50) break;
      ledgers.add(ledgerRow(l));
    }
    m.put("ledger", ledgers);
    List<Map<String, Object>> redeems = new ArrayList<>();
    for (PointsRedeemRecord r :
        pointsRedeemRecordRepository.findByUserIdOrderByCreateTimeDesc(p.getId())) {
      if (redeems.size() >= 30) break;
      redeems.add(redeemRow(r));
    }
    m.put("redemptions", redeems);
    PointsService.ExpiringSummary ex = pointsService.expiringSummaryForUser(p.getId());
    Map<String, Object> exp = new LinkedHashMap<>();
    exp.put("expiryEnabled", ex.expiryEnabled());
    exp.put("remindDays", ex.remindDays());
    exp.put("pointsInRemindWindow", ex.pointsInRemindWindow());
    exp.put(
        "nearestExpireAt",
        ex.nearestExpireAt() != null ? ex.nearestExpireAt().toString() : null);
    exp.put("validityMonths", pointsPolicyConfig.getValidityMonths());
    m.put("expiring", exp);
    return ApiResponse.success(m);
  }

  @PostMapping("/redeem/{itemId}")
  @PreAuthorize("hasRole('USER')")
  public ApiResponse<Map<String, Object>> redeem(@PathVariable Long itemId) {
    UserPrincipal p = SecurityUtils.currentUser();
    PointsRedeemRecord rec = pointsService.redeem(p.getId(), itemId);
    DonationUser u = donationUserRepository.findById(p.getId()).orElseThrow();
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("record", rec);
    m.put("pointsBalance", u.getPointsBalance() != null ? u.getPointsBalance() : 0);
    return ApiResponse.success(m);
  }

  private Map<String, Object> ledgerRow(PointsLedger l) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("id", l.getId());
    m.put("delta", l.getDelta());
    m.put("reason", l.getReason());
    m.put("refDonationId", l.getRefDonationId());
    m.put("refItemId", l.getRefItemId());
    m.put("createTime", l.getCreateTime() != null ? l.getCreateTime().toString() : "");
    m.put(
        "summary",
        summarizeLedger(l));
    return m;
  }

  private String summarizeLedger(PointsLedger l) {
    if (PointsService.REASON_DONATION_APPROVED.equals(l.getReason())) {
      return "捐赠审核通过奖励";
    }
    if (PointsService.REASON_REDEEM.equals(l.getReason())) {
      return l.getRefItemId() != null
          ? redeemItemRepository
              .findById(l.getRefItemId())
              .map(RedeemItem::getName)
              .map(n -> "兑换「" + n + "」")
              .orElse("积分兑换")
          : "积分兑换";
    }
    if (PointsService.REASON_EXPIRE.equals(l.getReason())) {
      return "积分到期清零";
    }
    return l.getReason();
  }

  private Map<String, Object> redeemRow(PointsRedeemRecord r) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("id", r.getId());
    m.put("itemId", r.getItemId());
    m.put(
        "itemName",
        redeemItemRepository
            .findById(r.getItemId())
            .map(RedeemItem::getName)
            .orElse(""));
    m.put("pointsSpent", r.getPointsSpent());
    m.put("createTime", r.getCreateTime() != null ? r.getCreateTime().toString() : "");
    return m;
  }
}
