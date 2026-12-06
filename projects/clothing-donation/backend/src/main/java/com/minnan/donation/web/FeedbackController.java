package com.minnan.donation.web;

import com.minnan.donation.domain.*;
import com.minnan.donation.repo.DonationMatchRepository;
import com.minnan.donation.repo.ReceiptFeedbackRepository;
import com.minnan.donation.repo.RecipientDemandRepository;
import com.minnan.donation.security.UserPrincipal;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 受赠机构对匹配单的「收货确认 / 实收反馈」，与用户捐赠体验反馈 {@link UserFeedbackController} 路径区分 */
@RestController
@RequestMapping("/api/receipt-feedback")
@RequiredArgsConstructor
public class FeedbackController {

  private final DonationMatchRepository donationMatchRepository;
  private final RecipientDemandRepository recipientDemandRepository;
  private final ReceiptFeedbackRepository receiptFeedbackRepository;

  public record FeedbackRequest(
      @NotNull Long matchId,
      @NotNull @Min(0) Integer actualQuantity,
      String conditionFeedback) {}

  @PostMapping
  public ApiResponse<ReceiptFeedback> submit(@RequestBody FeedbackRequest req) {
    UserPrincipal u = SecurityUtils.currentUser();
    if (u.getRole() != UserRole.RECIPIENT) {
      throw new IllegalArgumentException("仅受赠方可确认收货");
    }
    DonationMatch m =
        donationMatchRepository
            .findById(req.matchId())
            .orElseThrow(() -> new IllegalArgumentException("匹配记录不存在"));
    RecipientDemand d =
        recipientDemandRepository
            .findById(m.getDemandId())
            .orElseThrow(() -> new IllegalArgumentException("需求不存在"));
    if (!d.getRecipientUserId().equals(u.getId())) {
      throw new IllegalArgumentException("无权反馈该单");
    }
    if (receiptFeedbackRepository.findByMatchId(m.getId()).isPresent()) {
      throw new IllegalArgumentException("已提交过反馈");
    }
    ReceiptFeedback fb = new ReceiptFeedback();
    fb.setMatchId(m.getId());
    fb.setActualQuantity(req.actualQuantity());
    fb.setConditionFeedback(req.conditionFeedback());
    fb.setRecipientUserId(u.getId());
    return ApiResponse.success(receiptFeedbackRepository.save(fb));
  }
}
