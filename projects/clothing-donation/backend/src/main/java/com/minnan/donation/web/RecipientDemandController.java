package com.minnan.donation.web;

import com.minnan.donation.domain.AuditStatus;
import com.minnan.donation.domain.DonationMatch;
import com.minnan.donation.domain.RecipientDemand;
import com.minnan.donation.domain.UserRole;
import com.minnan.donation.repo.DonationMatchRepository;
import com.minnan.donation.repo.ReceiptFeedbackRepository;
import com.minnan.donation.repo.RecipientDemandRepository;
import com.minnan.donation.security.UserPrincipal;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/demands")
@RequiredArgsConstructor
public class RecipientDemandController {

  private final RecipientDemandRepository recipientDemandRepository;
  private final DonationMatchRepository donationMatchRepository;
  private final ReceiptFeedbackRepository receiptFeedbackRepository;

  public record CreateDemandRequest(
      @NotBlank String clothingType,
      @NotNull @Min(1) Integer quantity,
      @NotBlank String targetGroup,
      @NotBlank String receiveAddress,
      String remark) {}

  @PostMapping
  public ApiResponse<RecipientDemand> create(@RequestBody CreateDemandRequest req) {
    UserPrincipal u = SecurityUtils.currentUser();
    if (u.getRole() != UserRole.RECIPIENT) {
      throw new IllegalArgumentException("仅受赠机构账号可提交需求");
    }
    RecipientDemand d = new RecipientDemand();
    d.setRecipientUserId(u.getId());
    d.setClothingType(req.clothingType());
    d.setQuantity(req.quantity());
    d.setTargetGroup(req.targetGroup());
    d.setReceiveAddress(req.receiveAddress());
    d.setRemark(req.remark());
    d.setAuditStatus(AuditStatus.PENDING);
    return ApiResponse.success(recipientDemandRepository.save(d));
  }

  @GetMapping("/mine")
  public ApiResponse<List<RecipientDemand>> mine() {
    UserPrincipal u = SecurityUtils.currentUser();
    if (u.getRole() != UserRole.RECIPIENT) {
      throw new IllegalArgumentException("仅受赠方可查看");
    }
    return ApiResponse.success(
        recipientDemandRepository.findByRecipientUserIdOrderByCreateTimeDesc(u.getId()));
  }

  @GetMapping("/{id}/status")
  public ApiResponse<Map<String, Object>> status(@PathVariable Long id) {
    UserPrincipal u = SecurityUtils.currentUser();
    RecipientDemand d =
        recipientDemandRepository
            .findById(id)
            .orElseThrow(() -> new IllegalArgumentException("需求不存在"));
    if (u.getRole() != UserRole.ADMIN
        && u.getRole() == UserRole.RECIPIENT
        && !d.getRecipientUserId().equals(u.getId())) {
      throw new IllegalArgumentException("无权查看");
    }
    List<DonationMatch> matches = donationMatchRepository.findByDemandId(id);
    Map<String, Object> res = new HashMap<>();
    res.put("demand", d);
    res.put(
        "matches",
        matches.stream()
            .map(
                m -> {
                  Map<String, Object> row = new HashMap<>();
                  row.put("match", m);
                  receiptFeedbackRepository
                      .findByMatchId(m.getId())
                      .ifPresent(f -> row.put("feedback", f));
                  return row;
                })
            .collect(Collectors.toList()));
    return ApiResponse.success(res);
  }
}
