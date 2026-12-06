package com.minnan.donation.web;

import com.minnan.donation.domain.DonationFeedback;
import com.minnan.donation.domain.UserRole;
import com.minnan.donation.repo.DonationFeedbackRepository;
import com.minnan.donation.security.UserPrincipal;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
public class UserFeedbackController {

  private final DonationFeedbackRepository donationFeedbackRepository;

  public record SubmitBody(
      Long donationId, Integer rating, @NotBlank String title, @NotBlank String content, String imageUrl) {}

  /** 用户或受赠机构提交捐赠/平台相关反馈 */
  @PostMapping
  public ApiResponse<DonationFeedback> submit(@RequestBody SubmitBody body) {
    UserPrincipal p = SecurityUtils.currentUser();
    if (p.getRole() != UserRole.USER && p.getRole() != UserRole.RECIPIENT) {
      throw new IllegalArgumentException("仅用户或受赠机构可提交反馈");
    }
    if (body.rating() != null && (body.rating() < 1 || body.rating() > 5)) {
      throw new IllegalArgumentException("评分范围为 1～5");
    }
    DonationFeedback f = new DonationFeedback();
    f.setUserId(p.getId());
    f.setAuthorRole(p.getRole());
    f.setDonationId(body.donationId());
    f.setTitle(body.title().trim());
    f.setContent(body.content().trim());
    f.setImageUrl(body.imageUrl());
    f.setRating(body.rating());
    f.setCreateTime(LocalDateTime.now());
    return ApiResponse.success(donationFeedbackRepository.save(f));
  }

  @GetMapping("/mine")
  public ApiResponse<List<DonationFeedback>> mine() {
    UserPrincipal p = SecurityUtils.currentUser();
    if (p.getRole() != UserRole.USER && p.getRole() != UserRole.RECIPIENT) {
      throw new IllegalArgumentException("仅用户或受赠机构可查看反馈");
    }
    return ApiResponse.success(
        donationFeedbackRepository.findByUserIdAndAuthorRoleOrderByCreateTimeDesc(
            p.getId(), p.getRole()));
  }
}
