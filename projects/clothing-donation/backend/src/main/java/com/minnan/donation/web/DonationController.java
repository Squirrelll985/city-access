package com.minnan.donation.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.minnan.donation.domain.*;
import com.minnan.donation.repo.*;
import com.minnan.donation.security.UserPrincipal;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/donations")
@RequiredArgsConstructor
public class DonationController {

  private final ClothingDonationRepository clothingDonationRepository;
  private final DonationMatchRepository donationMatchRepository;
  private final DestinationRecordRepository destinationRecordRepository;
  private final DonationPointRepository donationPointRepository;
  private final ReceiptFeedbackRepository receiptFeedbackRepository;
  private final ObjectMapper objectMapper;

  public record CreateDonationRequest(
      @NotNull Long pointId,
      @NotBlank String clothingType,
      @NotNull @Min(1) Integer quantity,
      @NotBlank String itemCondition,
      String remark,
      List<String> photoUrls) {}

  @PostMapping
  public ApiResponse<ClothingDonation> create(@RequestBody CreateDonationRequest req)
      throws JsonProcessingException {
    UserPrincipal u = SecurityUtils.currentUser();
    if (u.getRole() != UserRole.USER) {
      throw new IllegalArgumentException("仅用户账号可登记捐赠");
    }
    donationPointRepository
        .findById(req.pointId())
        .filter(DonationPoint::getEnabled)
        .orElseThrow(() -> new IllegalArgumentException("捐赠点无效"));
    ClothingDonation d = new ClothingDonation();
    d.setDonorUserId(u.getId());
    d.setPointId(req.pointId());
    d.setClothingType(req.clothingType());
    d.setQuantity(req.quantity());
    d.setItemCondition(req.itemCondition());
    d.setRemark(req.remark());
    if (req.photoUrls() != null && !req.photoUrls().isEmpty()) {
      d.setPhotoUrls(objectMapper.writeValueAsString(req.photoUrls()));
    }
    d.setAuditStatus(AuditStatus.PENDING);
    return ApiResponse.success(clothingDonationRepository.save(d));
  }

  @GetMapping("/mine")
  public ApiResponse<List<ClothingDonation>> mine() {
    UserPrincipal u = SecurityUtils.currentUser();
    if (u.getRole() != UserRole.USER) {
      throw new IllegalArgumentException("仅用户可查看");
    }
    return ApiResponse.success(
        clothingDonationRepository.findByDonorUserIdOrderByCreateTimeDesc(u.getId()));
  }

  @GetMapping("/{id}/trace")
  public ApiResponse<Map<String, Object>> trace(@PathVariable Long id) {
    UserPrincipal u = SecurityUtils.currentUser();
    ClothingDonation d =
        clothingDonationRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("记录不存在"));
    if (u.getRole() != UserRole.ADMIN
        && u.getRole() == UserRole.USER
        && !d.getDonorUserId().equals(u.getId())) {
      throw new IllegalArgumentException("无权查看");
    }
    Map<String, Object> res = new HashMap<>();
    res.put("donation", d);
    donationMatchRepository
        .findByDonationId(id)
        .ifPresent(m -> res.put("match", m));
    res.put("destinations", destinationRecordRepository.findByDonationIdOrderByRecordTimeAsc(id));
    donationMatchRepository
        .findByDonationId(id)
        .flatMap(m -> receiptFeedbackRepository.findByMatchId(m.getId()))
        .ifPresent(f -> res.put("feedback", f));
    return ApiResponse.success(res);
  }
}
