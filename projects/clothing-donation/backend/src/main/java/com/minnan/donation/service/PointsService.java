package com.minnan.donation.service;

import com.minnan.donation.domain.*;
import com.minnan.donation.repo.*;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PointsService {

  public static final int POINTS_PER_CLOTHING_ITEM = 10;
  public static final String REASON_DONATION_APPROVED = "DONATION_APPROVED";
  public static final String REASON_REDEEM = "REDEEM";
  public static final String REASON_EXPIRE = "POINTS_EXPIRED";

  private final DonationUserRepository donationUserRepository;
  private final ClothingDonationRepository clothingDonationRepository;
  private final PointsLedgerRepository pointsLedgerRepository;
  private final RedeemItemRepository redeemItemRepository;
  private final PointsRedeemRecordRepository pointsRedeemRecordRepository;
  private final PointsGrantBatchRepository pointsGrantBatchRepository;
  private final PointsPolicyConfig pointsPolicyConfig;

  /** 捐赠单首次审核通过时，按件数 ×10 给捐赠人（仅用户）发放积分，幂等 */
  @Transactional
  public void grantOnDonationApprovedIfNeeded(Long donationId) {
    if (donationId == null) {
      return;
    }
    if (pointsLedgerRepository.existsByRefDonationId(donationId)) {
      if (!pointsGrantBatchRepository.existsByRefDonationId(donationId)) {
        clothingDonationRepository
            .findById(donationId)
            .ifPresent(d -> repairUserBatchesFromLedger(d.getDonorUserId()));
      }
      return;
    }
    ClothingDonation d =
        clothingDonationRepository.findById(donationId).orElse(null);
    if (d == null || d.getAuditStatus() != AuditStatus.APPROVED) {
      return;
    }
    DonationUser donor = donationUserRepository.findById(d.getDonorUserId()).orElse(null);
    if (donor == null) {
      return;
    }
    int qty = d.getQuantity() != null ? d.getQuantity() : 0;
    if (qty <= 0) {
      return;
    }
    int delta = qty * POINTS_PER_CLOTHING_ITEM;
    donor.setPointsBalance(safeInt(donor.getPointsBalance()) + delta);
    donationUserRepository.save(donor);
    LocalDateTime now = LocalDateTime.now();
    PointsLedger l = new PointsLedger();
    l.setUserId(donor.getId());
    l.setDelta(delta);
    l.setReason(REASON_DONATION_APPROVED);
    l.setRefDonationId(donationId);
    l.setCreateTime(now);
    pointsLedgerRepository.save(l);

    if (!pointsGrantBatchRepository.existsByRefDonationId(donationId)) {
      PointsGrantBatch b = new PointsGrantBatch();
      b.setUserId(donor.getId());
      b.setRefDonationId(donationId);
      b.setAmountRemaining(delta);
      b.setExpireAt(now.plusMonths(pointsPolicyConfig.getValidityMonths()));
      b.setCreateTime(now);
      pointsGrantBatchRepository.save(b);
    }
  }

  /** 启动或数据修复：补发历史上已审核通过但未记台账的捐赠积分 */
  @Transactional
  public void backfillMissingDonationPoints() {
    for (ClothingDonation d : clothingDonationRepository.findAll()) {
      if (d.getAuditStatus() == AuditStatus.APPROVED && d.getId() != null) {
        grantOnDonationApprovedIfNeeded(d.getId());
      }
    }
  }

  /** 首次部署：从积分流水重建批次（仅当批次表为空时执行一次） */
  @Transactional
  public void reconcileBatchesFromLedgerIfNeeded() {
    if (pointsGrantBatchRepository.count() > 0) {
      return;
    }
    int months = pointsPolicyConfig.getValidityMonths();
    for (DonationUser u : donationUserRepository.findAll()) {
      reconcileUserFromLedger(u.getId(), months);
    }
    log.info("积分批次已从流水完成一次性迁移");
  }

  /** 删除该用户全部批次并按流水重放（用于升级后流水已有但批次缺失的修复） */
  @Transactional
  public void repairUserBatchesFromLedger(Long userId) {
    pointsGrantBatchRepository.deleteByUserId(userId);
    reconcileUserFromLedger(userId, pointsPolicyConfig.getValidityMonths());
  }

  private void reconcileUserFromLedger(Long userId, int validityMonths) {
    List<PointsLedger> ledgers = pointsLedgerRepository.findByUserIdOrderByCreateTimeAsc(userId);
    /** 同一捐赠单只保留一个 SimGrant，避免多条流水重复插入违反 ref_donation_id 唯一约束 */
    Map<Long, SimGrant> byDonationId = new LinkedHashMap<>();
    List<SimGrant> noRefGrants = new ArrayList<>();

    for (PointsLedger L : ledgers) {
      if (L.getDelta() > 0 && REASON_DONATION_APPROVED.equals(L.getReason())) {
        LocalDateTime grantTime = L.getCreateTime() != null ? L.getCreateTime() : LocalDateTime.now();
        LocalDateTime expireAt = grantTime.plusMonths(validityMonths);
        Long rid = L.getRefDonationId();
        if (rid == null) {
          noRefGrants.add(new SimGrant(null, L.getDelta(), expireAt, grantTime));
        } else {
          byDonationId.merge(
              rid,
              new SimGrant(rid, L.getDelta(), expireAt, grantTime),
              (a, b) -> {
                boolean aEarlier = a.grantTime.isBefore(b.grantTime);
                int total = a.remaining + b.remaining;
                LocalDateTime earliest = aEarlier ? a.grantTime : b.grantTime;
                return new SimGrant(
                    rid, total, earliest.plusMonths(validityMonths), earliest);
              });
        }
      } else if (L.getDelta() < 0
          && (REASON_REDEEM.equals(L.getReason()) || REASON_EXPIRE.equals(L.getReason()))) {
        List<SimGrant> forDeduct = new ArrayList<>(byDonationId.values());
        forDeduct.addAll(noRefGrants);
        deductFifo(forDeduct, -L.getDelta());
      }
    }

    for (SimGrant s : byDonationId.values()) {
      persistReconciledBatch(userId, s);
    }
    for (SimGrant s : noRefGrants) {
      persistReconciledBatch(userId, s);
    }
  }

  private void persistReconciledBatch(Long userId, SimGrant s) {
    if (s.remaining <= 0) {
      return;
    }
    if (s.refDonationId != null
        && pointsGrantBatchRepository.existsByRefDonationId(s.refDonationId)) {
      log.warn(
          "跳过重复积分批次：捐赠单 {} 已有批次记录（请检查 points_ledger 是否对同一捐赠重复入账或 user_id 是否与捐赠人不一致）",
          s.refDonationId);
      return;
    }
    PointsGrantBatch b = new PointsGrantBatch();
    b.setUserId(userId);
    b.setRefDonationId(s.refDonationId);
    b.setAmountRemaining(s.remaining);
    b.setExpireAt(s.expireAt);
    b.setCreateTime(s.grantTime);
    pointsGrantBatchRepository.save(b);
  }

  private static void deductFifo(List<SimGrant> sim, int cost) {
    sim.sort(Comparator.comparing(SimGrant::getExpireAt));
    int left = cost;
    for (SimGrant s : sim) {
      if (left <= 0) {
        break;
      }
      int take = Math.min(s.remaining, left);
      s.remaining -= take;
      left -= take;
    }
    if (left > 0) {
      log.warn("用户积分批次扣减出现尾差 {}，可能历史数据与余额不完全一致", left);
    }
  }

  @Transactional
  public PointsRedeemRecord redeem(Long userId, Long itemId) {
    DonationUser u =
        donationUserRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
    RedeemItem item =
        redeemItemRepository.findById(itemId).orElseThrow(() -> new IllegalArgumentException("礼品不存在"));
    if (!item.isEnabled()) {
      throw new IllegalArgumentException("该礼品已下架");
    }
    int cost = item.getCostPoints();
    int bal = safeInt(u.getPointsBalance());
    if (bal < cost) {
      throw new IllegalArgumentException("积分不足");
    }
    deductFromBatches(userId, cost);
    if (item.getStock() != null) {
      if (item.getStock() <= 0) {
        throw new IllegalArgumentException("库存不足");
      }
      item.setStock(item.getStock() - 1);
      redeemItemRepository.save(item);
    }
    u.setPointsBalance(bal - cost);
    donationUserRepository.save(u);
    PointsLedger ledger = new PointsLedger();
    ledger.setUserId(userId);
    ledger.setDelta(-cost);
    ledger.setReason(REASON_REDEEM);
    ledger.setRefItemId(itemId);
    ledger.setCreateTime(LocalDateTime.now());
    pointsLedgerRepository.save(ledger);
    PointsRedeemRecord rec = new PointsRedeemRecord();
    rec.setUserId(userId);
    rec.setItemId(itemId);
    rec.setPointsSpent(cost);
    rec.setStatus("COMPLETED");
    rec.setCreateTime(LocalDateTime.now());
    return pointsRedeemRecordRepository.save(rec);
  }

  private void deductFromBatches(Long userId, int cost) {
    int left = cost;
    List<PointsGrantBatch> list =
        pointsGrantBatchRepository.findByUserIdAndAmountRemainingGreaterThanOrderByExpireAtAsc(
            userId, 0);
    for (PointsGrantBatch b : list) {
      if (left <= 0) {
        break;
      }
      int inB = b.getAmountRemaining();
      int take = Math.min(inB, left);
      b.setAmountRemaining(inB - take);
      left -= take;
      pointsGrantBatchRepository.save(b);
    }
    if (left > 0) {
      throw new IllegalStateException("积分批次不足，请同步联系管理员处理");
    }
  }

  /** 定时任务：到期未使用的批次清零 */
  @Transactional
  public void expireDueBatches() {
    if (!pointsPolicyConfig.isExpiryEnabled()) {
      return;
    }
    LocalDateTime now = LocalDateTime.now();
    List<PointsGrantBatch> due =
        pointsGrantBatchRepository.findByExpireAtBeforeAndAmountRemainingGreaterThan(now, 0);
    for (PointsGrantBatch b : due) {
      expireOneBatch(b, now);
    }
  }

  private void expireOneBatch(PointsGrantBatch b, LocalDateTime now) {
    int lost = b.getAmountRemaining();
    if (lost <= 0) {
      return;
    }
    b.setAmountRemaining(0);
    pointsGrantBatchRepository.save(b);
    DonationUser u =
        donationUserRepository
            .findById(b.getUserId())
            .orElseThrow(() -> new IllegalStateException("用户不存在"));
    int bal = safeInt(u.getPointsBalance());
    u.setPointsBalance(Math.max(0, bal - lost));
    donationUserRepository.save(u);
    PointsLedger l = new PointsLedger();
    l.setUserId(b.getUserId());
    l.setDelta(-lost);
    l.setReason(REASON_EXPIRE);
    l.setRefDonationId(b.getRefDonationId());
    l.setCreateTime(now);
    pointsLedgerRepository.save(l);
  }

  /** 当前用户在提醒窗口内即将到期的积分合计（用于前端提示） */
  public ExpiringSummary expiringSummaryForUser(Long userId) {
    int remindDays = pointsPolicyConfig.getRemindDaysBefore();
    boolean enabled = pointsPolicyConfig.isExpiryEnabled();
    LocalDateTime now = LocalDateTime.now();
    LocalDateTime horizon = now.plusDays(remindDays);
    int sum = 0;
    LocalDateTime nearest = null;
    List<PointsGrantBatch> mine =
        pointsGrantBatchRepository.findByUserIdAndAmountRemainingGreaterThanOrderByExpireAtAsc(
            userId, 0);
    for (PointsGrantBatch b : mine) {
      if (b.getExpireAt().isAfter(now) && !b.getExpireAt().isAfter(horizon)) {
        sum += b.getAmountRemaining();
        if (nearest == null || b.getExpireAt().isBefore(nearest)) {
          nearest = b.getExpireAt();
        }
      }
    }
    return new ExpiringSummary(enabled, remindDays, sum, nearest);
  }

  public record ExpiringSummary(
      boolean expiryEnabled, int remindDays, int pointsInRemindWindow, LocalDateTime nearestExpireAt) {}

  private static int safeInt(Integer v) {
    return Optional.ofNullable(v).orElse(0);
  }

  private static final class SimGrant {
    final Long refDonationId;
    int remaining;
    final LocalDateTime expireAt;
    final LocalDateTime grantTime;

    SimGrant(Long refDonationId, int remaining, LocalDateTime expireAt, LocalDateTime grantTime) {
      this.refDonationId = refDonationId;
      this.remaining = remaining;
      this.expireAt = expireAt;
      this.grantTime = grantTime;
    }

    LocalDateTime getExpireAt() {
      return expireAt;
    }
  }
}
