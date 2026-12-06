package com.minnan.donation.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.minnan.donation.domain.*;
import com.minnan.donation.repo.*;
import com.minnan.donation.security.UserPrincipal;
import com.minnan.donation.service.AdminDashboardService;
import com.minnan.donation.service.PointsService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

  private final AdminUserRepository adminUserRepository;
  private final DonationUserRepository donationUserRepository;
  private final RecipientUserRepository recipientUserRepository;
  private final DonationPointRepository donationPointRepository;
  private final ClothingDonationRepository clothingDonationRepository;
  private final RecipientDemandRepository recipientDemandRepository;
  private final DonationMatchRepository donationMatchRepository;
  private final DestinationRecordRepository destinationRecordRepository;
  private final NoticeRepository noticeRepository;
  private final ObjectMapper objectMapper;
  private final AdminDashboardService adminDashboardService;
  private final DonationFeedbackRepository donationFeedbackRepository;
  private final RedeemItemRepository redeemItemRepository;
  private final PointsRedeemRecordRepository pointsRedeemRecordRepository;
  private final PointsService pointsService;
  private final PointsLedgerRepository pointsLedgerRepository;
  private final PointsGrantBatchRepository pointsGrantBatchRepository;
  private final SysSettingRepository sysSettingRepository;

  @GetMapping("/dashboard-full")
  public ApiResponse<Map<String, Object>> dashboardFull() {
    return ApiResponse.success(adminDashboardService.buildDashboard());
  }

  @GetMapping("/analytics/clothing-types")
  public ApiResponse<List<Map<String, Object>>> clothingTypes() {
    List<Map<String, Object>> list = new ArrayList<>();
    for (Object[] row : clothingDonationRepository.countGroupByClothingType()) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("name", row[0] != null ? row[0].toString() : "其他");
      m.put("count", ((Number) row[1]).longValue());
      list.add(m);
    }
    return ApiResponse.success(list);
  }

  @GetMapping("/feedback")
  public ApiResponse<List<Map<String, Object>>> feedbackList() {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (DonationFeedback f : donationFeedbackRepository.findAllByOrderByCreateTimeDesc()) {
      String uname = "";
      String rname = "";
      if (f.getAuthorRole() == UserRole.RECIPIENT) {
        RecipientUser ru = recipientUserRepository.findById(f.getUserId()).orElse(null);
        if (ru != null) {
          uname = ru.getUsername();
          rname = ru.getRealName() != null ? ru.getRealName() : "";
        }
      } else {
        DonationUser du = donationUserRepository.findById(f.getUserId()).orElse(null);
        if (du != null) {
          uname = du.getUsername();
          rname = du.getRealName() != null ? du.getRealName() : "";
        }
      }
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", f.getId());
      m.put("userId", f.getUserId());
      m.put("username", uname);
      m.put("realName", rname);
      m.put("donationId", f.getDonationId());
      m.put("title", f.getTitle());
      m.put("content", f.getContent());
      m.put("imageUrl", f.getImageUrl());
      m.put("rating", f.getRating());
      m.put("adminReply", f.getAdminReply());
      m.put(
          "createTime",
          f.getCreateTime() != null ? f.getCreateTime().toString() : "");
      m.put(
          "replyTime",
          f.getReplyTime() != null ? f.getReplyTime().toString() : "");
      rows.add(m);
    }
    return ApiResponse.success(rows);
  }

  public record FeedbackReplyBody(@NotBlank String reply) {}

  @PutMapping("/feedback/{id}/reply")
  public ApiResponse<DonationFeedback> replyFeedback(
      @PathVariable Long id, @RequestBody FeedbackReplyBody body) {
    UserPrincipal admin = SecurityUtils.currentUser();
    DonationFeedback f =
        donationFeedbackRepository
            .findById(id)
            .orElseThrow(() -> new IllegalArgumentException("不存在"));
    f.setAdminReply(body.reply());
    f.setAdminId(admin.getId());
    f.setReplyTime(LocalDateTime.now());
    return ApiResponse.success(donationFeedbackRepository.save(f));
  }

  @GetMapping("/donation-users")
  public ApiResponse<List<Map<String, Object>>> donationUsers() {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (DonationUser u : donationUserRepository.findAll()) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", u.getId());
      m.put("username", u.getUsername());
      m.put("realName", u.getRealName());
      m.put("phone", u.getPhone());
      m.put("email", u.getEmail());
      m.put("nickname", u.getNickname());
      m.put("status", u.getStatus());
      m.put("pointsBalance", u.getPointsBalance());
      m.put("role", "USER");
      rows.add(m);
    }
    return ApiResponse.success(rows);
  }

  @GetMapping("/recipient-users")
  public ApiResponse<List<RecipientUser>> recipientUsers() {
    return ApiResponse.success(recipientUserRepository.findAll());
  }

  @GetMapping("/admins")
  public ApiResponse<List<AdminUser>> admins() {
    return ApiResponse.success(adminUserRepository.findAll());
  }

  @GetMapping("/sys-settings")
  public ApiResponse<Map<String, Object>> sysSettings() {
    Map<String, Object> defaults = new LinkedHashMap<>();
    defaults.put("siteName", "衣物捐赠管理系统");
    defaults.put("supportPhone", "");
    defaults.put("supportEmail", "");
    defaults.put("noticeText", "欢迎使用衣物捐赠管理系统。");
    defaults.put("donationReviewHint", "管理员审核通过后将进入捐赠中心。");
    defaults.put("allowRegister", true);
    defaults.put("enablePointsMall", true);
    defaults.put("pointsValidityMonths", 12);
    defaults.put("pointsRemindDaysBefore", 30);
    defaults.put("pointsExpiryEnabled", true);
    for (SysSetting it : sysSettingRepository.findAll()) {
      Object value = it.getSettingValue();
      if ("true".equalsIgnoreCase(it.getSettingValue()) || "false".equalsIgnoreCase(it.getSettingValue())) {
        value = Boolean.parseBoolean(it.getSettingValue());
      }
      defaults.put(it.getSettingKey(), value);
    }
    normalizePointsSettingsNumbers(defaults);
    return ApiResponse.success(defaults);
  }

  private static void normalizePointsSettingsNumbers(Map<String, Object> defaults) {
    defaults.compute(
        "pointsValidityMonths",
        (k, v) -> parseIntSetting(v, 12));
    defaults.compute(
        "pointsRemindDaysBefore",
        (k, v) -> parseIntSetting(v, 30));
  }

  private static Object parseIntSetting(Object v, int def) {
    if (v instanceof Number n) {
      return n.intValue();
    }
    if (v instanceof String s) {
      try {
        return Integer.parseInt(s.trim());
      } catch (NumberFormatException e) {
        return def;
      }
    }
    return def;
  }

  public record SysSettingsBody(
      String siteName,
      String supportPhone,
      String supportEmail,
      String noticeText,
      String donationReviewHint,
      Boolean allowRegister,
      Boolean enablePointsMall,
      Integer pointsValidityMonths,
      Integer pointsRemindDaysBefore,
      Boolean pointsExpiryEnabled) {}

  @PutMapping("/sys-settings")
  public ApiResponse<Map<String, Object>> saveSysSettings(@RequestBody SysSettingsBody body) {
    Map<String, String> payload = new LinkedHashMap<>();
    payload.put("siteName", body.siteName() != null ? body.siteName().trim() : "");
    payload.put("supportPhone", body.supportPhone() != null ? body.supportPhone().trim() : "");
    payload.put("supportEmail", body.supportEmail() != null ? body.supportEmail().trim() : "");
    payload.put("noticeText", body.noticeText() != null ? body.noticeText().trim() : "");
    payload.put("donationReviewHint", body.donationReviewHint() != null ? body.donationReviewHint().trim() : "");
    payload.put("allowRegister", String.valueOf(Boolean.TRUE.equals(body.allowRegister())));
    payload.put("enablePointsMall", String.valueOf(Boolean.TRUE.equals(body.enablePointsMall())));
    payload.put(
        "pointsValidityMonths",
        String.valueOf(body.pointsValidityMonths() != null ? body.pointsValidityMonths() : 12));
    payload.put(
        "pointsRemindDaysBefore",
        String.valueOf(body.pointsRemindDaysBefore() != null ? body.pointsRemindDaysBefore() : 30));
    payload.put(
        "pointsExpiryEnabled",
        String.valueOf(body.pointsExpiryEnabled() != null ? body.pointsExpiryEnabled() : true));
    for (Map.Entry<String, String> e : payload.entrySet()) {
      SysSetting s = sysSettingRepository.findBySettingKey(e.getKey()).orElseGet(SysSetting::new);
      s.setSettingKey(e.getKey());
      s.setSettingValue(e.getValue());
      s.setUpdateTime(LocalDateTime.now());
      sysSettingRepository.save(s);
    }
    return sysSettings();
  }

  public record UserStatusBody(@NotNull Integer status) {}

  @PutMapping("/donation-users/{id}/status")
  public ApiResponse<DonationUser> donationUserStatus(
      @PathVariable Long id, @RequestBody UserStatusBody body) {
    DonationUser u =
        donationUserRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
    u.setStatus(body.status());
    return ApiResponse.success(donationUserRepository.save(u));
  }

  @PutMapping("/recipient-users/{id}/status")
  public ApiResponse<RecipientUser> recipientUserStatus(
      @PathVariable Long id, @RequestBody UserStatusBody body) {
    RecipientUser u =
        recipientUserRepository
            .findById(id)
            .orElseThrow(() -> new IllegalArgumentException("受赠机构账号不存在"));
    u.setStatus(body.status());
    return ApiResponse.success(recipientUserRepository.save(u));
  }

  @GetMapping("/points")
  public ApiResponse<List<DonationPoint>> points() {
    return ApiResponse.success(donationPointRepository.findAll());
  }

  public record PointBody(
      @NotBlank String name, String address, String description, String openTime, Boolean enabled) {}

  @PostMapping("/points")
  public ApiResponse<DonationPoint> createPoint(@RequestBody PointBody b) {
    DonationPoint p = new DonationPoint();
    p.setName(b.name());
    p.setAddress(b.address());
    p.setDescription(b.description());
    p.setOpenTime(b.openTime());
    p.setEnabled(b.enabled() != null ? b.enabled() : true);
    return ApiResponse.success(donationPointRepository.save(p));
  }

  @PutMapping("/points/{id}")
  public ApiResponse<DonationPoint> updatePoint(@PathVariable Long id, @RequestBody PointBody b) {
    DonationPoint p =
        donationPointRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("不存在"));
    p.setName(b.name());
    p.setAddress(b.address());
    p.setDescription(b.description());
    p.setOpenTime(b.openTime());
    if (b.enabled() != null) {
      p.setEnabled(b.enabled());
    }
    return ApiResponse.success(donationPointRepository.save(p));
  }

  @GetMapping("/donations")
  public ApiResponse<List<Map<String, Object>>> allDonations() {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (ClothingDonation d : clothingDonationRepository.findAll()) {
      DonationUser donor = donationUserRepository.findById(d.getDonorUserId()).orElse(null);
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", d.getId());
      m.put("donorUserId", d.getDonorUserId());
      m.put("donorName", donor != null && donor.getRealName() != null && !donor.getRealName().isBlank()
          ? donor.getRealName()
          : (donor != null ? donor.getUsername() : "用户" + d.getDonorUserId()));
      m.put("clothingType", d.getClothingType());
      m.put("quantity", d.getQuantity());
      m.put("itemCondition", d.getItemCondition());
      m.put("auditStatus", d.getAuditStatus() != null ? d.getAuditStatus().name() : "");
      m.put("createTime", d.getCreateTime() != null ? d.getCreateTime().toString() : "");
      m.put("isRecent", d.getCreateTime() != null && d.getCreateTime().isAfter(LocalDateTime.now().minusHours(24)));
      rows.add(m);
    }
    rows.sort(
        (a, b) -> {
          String sa = String.valueOf(a.get("auditStatus"));
          String sb = String.valueOf(b.get("auditStatus"));
          int wa = "PENDING".equals(sa) ? 0 : ("APPROVED".equals(sa) ? 1 : 2);
          int wb = "PENDING".equals(sb) ? 0 : ("APPROVED".equals(sb) ? 1 : 2);
          if (wa != wb) {
            return Integer.compare(wa, wb);
          }
          String ta = String.valueOf(a.get("createTime"));
          String tb = String.valueOf(b.get("createTime"));
          return tb.compareTo(ta);
        });
    return ApiResponse.success(rows);
  }

  public record DonationUpsertBody(
      Long donorUserId,
      Long pointId,
      String clothingType,
      Integer quantity,
      String itemCondition,
      AuditStatus auditStatus,
      String remark,
      List<String> photoUrls) {}

  @PostMapping("/donations")
  public ApiResponse<ClothingDonation> createDonation(
      @RequestBody DonationUpsertBody body) {
    ClothingDonation d = new ClothingDonation();
    applyDonationBody(d, body);
    d.setCreateTime(LocalDateTime.now());
    ClothingDonation saved = clothingDonationRepository.save(d);
    if (saved.getAuditStatus() == AuditStatus.APPROVED) {
      pointsService.grantOnDonationApprovedIfNeeded(saved.getId());
    }
    return ApiResponse.success(saved);
  }

  @PutMapping("/donations/{id}")
  public ApiResponse<ClothingDonation> updateDonation(
      @PathVariable Long id, @RequestBody DonationUpsertBody body) {
    ClothingDonation d =
        clothingDonationRepository
            .findById(id)
            .orElseThrow(() -> new IllegalArgumentException("该捐赠记录不存在"));
    applyDonationBody(d, body);
    ClothingDonation saved = clothingDonationRepository.save(d);
    if (saved.getAuditStatus() == AuditStatus.APPROVED) {
      pointsService.grantOnDonationApprovedIfNeeded(saved.getId());
    }
    return ApiResponse.success(saved);
  }

  private void applyDonationBody(ClothingDonation d, DonationUpsertBody b) {
    if (b.donorUserId() == null) {
      throw new IllegalArgumentException("请选择捐赠人");
    }
    if (b.pointId() == null) {
      throw new IllegalArgumentException("请选择捐赠点位");
    }
    if (b.clothingType() == null || b.clothingType().isBlank()) {
      throw new IllegalArgumentException("请填写衣物类型");
    }
    if (b.quantity() == null) {
      throw new IllegalArgumentException("请填写数量");
    }
    if (b.itemCondition() == null || b.itemCondition().isBlank()) {
      throw new IllegalArgumentException("请填写衣物新旧程度");
    }
    d.setDonorUserId(b.donorUserId());
    d.setPointId(b.pointId());
    d.setClothingType(b.clothingType());
    d.setQuantity(b.quantity());
    d.setItemCondition(b.itemCondition());
    d.setRemark(b.remark());
    d.setAuditStatus(b.auditStatus() != null ? b.auditStatus() : AuditStatus.PENDING);
    if (b.photoUrls() != null) {
      try {
        d.setPhotoUrls(objectMapper.writeValueAsString(b.photoUrls()));
      } catch (JsonProcessingException e) {
        throw new IllegalArgumentException("图片地址格式不正确");
      }
    }
  }

  public record AuditBody(boolean approve, String remark) {}

  @PostMapping("/donations/{id}/audit")
  public ApiResponse<ClothingDonation> auditDonation(
      @PathVariable Long id, @RequestBody AuditBody body) {
    UserPrincipal admin = SecurityUtils.currentUser();
    ClothingDonation d =
        clothingDonationRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("不存在"));
    d.setAuditStatus(body.approve() ? AuditStatus.APPROVED : AuditStatus.REJECTED);
    d.setAuditRemark(body.remark());
    d.setAuditorId(admin.getId());
    d.setAuditTime(LocalDateTime.now());
    ClothingDonation saved = clothingDonationRepository.save(d);
    if (body.approve()) {
      pointsService.grantOnDonationApprovedIfNeeded(saved.getId());
    }
    return ApiResponse.success(saved);
  }

  @DeleteMapping("/donations/{id}")
  @Transactional
  public ApiResponse<Void> deleteDonation(@PathVariable Long id) {
    ClothingDonation donation =
        clothingDonationRepository
            .findById(id)
            .orElseThrow(() -> new IllegalArgumentException("该捐赠记录不存在"));
    Long donorId = donation.getDonorUserId();

    donationFeedbackRepository.findByDonationId(id).forEach(donationFeedbackRepository::delete);
    donationMatchRepository.findByDonationId(id).ifPresent(donationMatchRepository::delete);
    destinationRecordRepository
        .findByDonationIdOrderByRecordTimeAsc(id)
        .forEach(destinationRecordRepository::delete);
    pointsLedgerRepository.findByRefDonationId(id).forEach(pointsLedgerRepository::delete);
    pointsGrantBatchRepository.findByRefDonationId(id).ifPresent(pointsGrantBatchRepository::delete);

    clothingDonationRepository.delete(donation);

    if (donorId != null) {
      donationUserRepository.findById(donorId).ifPresent(user -> {
        int balance = pointsLedgerRepository.findByUserIdOrderByCreateTimeAsc(donorId).stream()
            .mapToInt(l -> l.getDelta() == null ? 0 : l.getDelta())
            .sum();
        user.setPointsBalance(Math.max(0, balance));
        donationUserRepository.save(user);
      });
    }

    return ApiResponse.success(null);
  }

  @GetMapping("/redeem-items")
  public ApiResponse<List<RedeemItem>> redeemItems() {
    return ApiResponse.success(redeemItemRepository.findAll());
  }

  public record RedeemItemBody(
      String name,
      String description,
      Integer costPoints,
      Integer stock,
      Boolean enabled,
      Integer sortOrder,
      String imageUrl) {}

  @PostMapping("/redeem-items")
  public ApiResponse<RedeemItem> createRedeemItem(@RequestBody RedeemItemBody b) {
    if (b.costPoints() == null || b.costPoints() <= 0) {
      throw new IllegalArgumentException("所需积分必须为正数");
    }
    RedeemItem i = new RedeemItem();
    i.setName(b.name() != null ? b.name().trim() : "");
    i.setDescription(b.description());
    i.setCostPoints(b.costPoints());
    i.setStock(b.stock());
    i.setEnabled(b.enabled() != null ? b.enabled() : true);
    i.setSortOrder(b.sortOrder() != null ? b.sortOrder() : 0);
    i.setImageUrl(normalizeOptionalUrl(b.imageUrl()));
    if (i.getName().isEmpty()) {
      throw new IllegalArgumentException("名称不能为空");
    }
    return ApiResponse.success(redeemItemRepository.save(i));
  }

  @PutMapping("/redeem-items/{id}")
  public ApiResponse<RedeemItem> updateRedeemItem(
      @PathVariable Long id, @RequestBody RedeemItemBody b) {
    RedeemItem i =
        redeemItemRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("不存在"));
    if (b.name() != null && !b.name().isBlank()) {
      i.setName(b.name().trim());
    }
    if (b.description() != null) {
      i.setDescription(b.description());
    }
    if (b.costPoints() != null) {
      if (b.costPoints() <= 0) {
        throw new IllegalArgumentException("所需积分必须为正数");
      }
      i.setCostPoints(b.costPoints());
    }
    if (b.stock() != null) {
      i.setStock(b.stock());
    }
    if (b.enabled() != null) {
      i.setEnabled(b.enabled());
    }
    if (b.sortOrder() != null) {
      i.setSortOrder(b.sortOrder());
    }
    if (b.imageUrl() != null) {
      i.setImageUrl(normalizeOptionalUrl(b.imageUrl()));
    }
    return ApiResponse.success(redeemItemRepository.save(i));
  }

  private static String normalizeOptionalUrl(String raw) {
    if (raw == null) {
      return null;
    }
    String s = raw.trim();
    return s.isEmpty() ? null : s;
  }

  /** 维护捐赠展示图：传入完整图片 URL 列表（可含 /uploads/... 或外链），将写入 JSON 覆盖原图 */
  public record DonationPhotosBody(List<String> photoUrls) {}

  @PutMapping("/donations/{id}/photos")
  public ApiResponse<ClothingDonation> updateDonationPhotos(
      @PathVariable Long id, @RequestBody DonationPhotosBody body)
      throws JsonProcessingException {
    ClothingDonation d =
        clothingDonationRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("不存在"));
    List<String> urls = body.photoUrls() != null ? body.photoUrls() : List.of();
    d.setPhotoUrls(objectMapper.writeValueAsString(urls));
    return ApiResponse.success(clothingDonationRepository.save(d));
  }

  @GetMapping("/demands")
  public ApiResponse<List<RecipientDemand>> allDemands() {
    return ApiResponse.success(recipientDemandRepository.findAll());
  }

  @PostMapping("/demands/{id}/audit")
  public ApiResponse<RecipientDemand> auditDemand(
      @PathVariable Long id, @RequestBody AuditBody body) {
    UserPrincipal admin = SecurityUtils.currentUser();
    RecipientDemand d =
        recipientDemandRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("不存在"));
    d.setAuditStatus(body.approve() ? AuditStatus.APPROVED : AuditStatus.REJECTED);
    d.setAuditRemark(body.remark());
    d.setAuditorId(admin.getId());
    d.setAuditTime(LocalDateTime.now());
    return ApiResponse.success(recipientDemandRepository.save(d));
  }

  @GetMapping("/matching/donations")
  public ApiResponse<List<ClothingDonation>> approvedUnmatchedDonations() {
    return ApiResponse.success(clothingDonationRepository.findApprovedUnmatched());
  }

  @GetMapping("/matching/demands")
  public ApiResponse<List<RecipientDemand>> approvedDemands() {
    return ApiResponse.success(recipientDemandRepository.findApprovedForMatching());
  }

  public record MatchBody(@NotNull Long donationId, @NotNull Long demandId, String remark) {}

  @PostMapping("/match")
  public ApiResponse<DonationMatch> createMatch(@RequestBody MatchBody body) {
    UserPrincipal admin = SecurityUtils.currentUser();
    ClothingDonation don =
        clothingDonationRepository
            .findById(body.donationId())
            .orElseThrow(() -> new IllegalArgumentException("捐赠记录不存在"));
    if (don.getAuditStatus() != AuditStatus.APPROVED) {
      throw new IllegalArgumentException("捐赠未审核通过");
    }
    if (donationMatchRepository.findByDonationId(don.getId()).isPresent()) {
      throw new IllegalArgumentException("该批衣物已匹配");
    }
    RecipientDemand dem =
        recipientDemandRepository
            .findById(body.demandId())
            .orElseThrow(() -> new IllegalArgumentException("需求不存在"));
    if (dem.getAuditStatus() != AuditStatus.APPROVED) {
      throw new IllegalArgumentException("需求未审核通过");
    }
    DonationMatch m = new DonationMatch();
    m.setDonationId(don.getId());
    m.setDemandId(dem.getId());
    m.setAdminId(admin.getId());
    m.setRemark(body.remark());
    m.setMatchStatus(MatchStatus.PENDING);
    return ApiResponse.success(donationMatchRepository.save(m));
  }

  @GetMapping("/matches")
  public ApiResponse<List<DonationMatch>> matches() {
    return ApiResponse.success(donationMatchRepository.findAll());
  }

  public record DestinationBody(
      @NotNull Long donationId,
      @NotBlank String stage,
      String locationInfo,
      String description) {}

  @PostMapping("/destinations")
  public ApiResponse<DestinationRecord> addDestination(@RequestBody DestinationBody body) {
    UserPrincipal admin = SecurityUtils.currentUser();
    if (!clothingDonationRepository.existsById(body.donationId())) {
      throw new IllegalArgumentException("捐赠记录不存在");
    }
    DestinationRecord r = new DestinationRecord();
    r.setDonationId(body.donationId());
    r.setStage(body.stage());
    r.setLocationInfo(body.locationInfo());
    r.setDescription(body.description());
    r.setOperatorId(admin.getId());
    return ApiResponse.success(destinationRecordRepository.save(r));
  }

  @GetMapping("/destinations")
  public ApiResponse<List<DestinationRecord>> listDest(@RequestParam Long donationId) {
    return ApiResponse.success(
        destinationRecordRepository.findByDonationIdOrderByRecordTimeAsc(donationId));
  }

  public record NoticeBody(
      @NotBlank String title, @NotBlank String content, String noticeType) {}

  @PostMapping("/notices")
  public ApiResponse<Notice> createNotice(@RequestBody NoticeBody body) {
    UserPrincipal admin = SecurityUtils.currentUser();
    Notice n = new Notice();
    n.setTitle(body.title());
    n.setContent(body.content());
    n.setNoticeType(body.noticeType() != null ? body.noticeType() : "ACTIVITY");
    n.setPublisherId(admin.getId());
    return ApiResponse.success(noticeRepository.save(n));
  }

  @DeleteMapping("/notices/{id}")
  public ApiResponse<Void> deleteNotice(@PathVariable Long id) {
    noticeRepository.deleteById(id);
    return ApiResponse.success();
  }

  /** 全站用户积分兑换记录（管理员查看） */
  @GetMapping("/points-redeem-records")
  public ApiResponse<List<Map<String, Object>>> pointsRedeemRecords() {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (PointsRedeemRecord r : pointsRedeemRecordRepository.findAllByOrderByCreateTimeDesc()) {
      DonationUser u = donationUserRepository.findById(r.getUserId()).orElse(null);
      RedeemItem it = redeemItemRepository.findById(r.getItemId()).orElse(null);
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", r.getId());
      m.put("userId", r.getUserId());
      m.put("username", u != null ? u.getUsername() : "");
      m.put("realName", u != null && u.getRealName() != null ? u.getRealName() : "");
      m.put("itemId", r.getItemId());
      m.put("itemName", it != null ? it.getName() : "");
      m.put("pointsSpent", r.getPointsSpent());
      m.put("status", r.getStatus());
      m.put("createTime", r.getCreateTime() != null ? r.getCreateTime().toString() : "");
      rows.add(m);
    }
    return ApiResponse.success(rows);
  }

  @DeleteMapping("/points-redeem-records/{id}")
  public ApiResponse<Void> deletePointsRedeemRecord(@PathVariable Long id) {
    if (!pointsRedeemRecordRepository.existsById(id)) {
      throw new IllegalArgumentException("记录不存在");
    }
    pointsRedeemRecordRepository.deleteById(id);
    return ApiResponse.success();
  }

  @GetMapping("/stats")
  public ApiResponse<Map<String, Object>> stats() {
    Map<String, Object> m = new HashMap<>();
    m.put(
        "users",
        donationUserRepository.count()
            + recipientUserRepository.count()
            + adminUserRepository.count());
    m.put(
        "donationsPending",
        clothingDonationRepository.findByAuditStatusOrderByCreateTimeDesc(AuditStatus.PENDING).size());
    m.put("donationsApproved", clothingDonationRepository.findApprovedUnmatched().size());
    m.put("demandsPending",
        recipientDemandRepository.findByAuditStatusOrderByCreateTimeDesc(AuditStatus.PENDING).size());
    m.put("matches", donationMatchRepository.count());
    m.put("points", donationPointRepository.count());
    return ApiResponse.success(m);
  }
}
