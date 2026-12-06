package com.minnan.donation.web;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.minnan.donation.domain.ClothingDonation;
import com.minnan.donation.domain.DonationUser;
import com.minnan.donation.repo.ClothingDonationRepository;
import com.minnan.donation.repo.DonationUserRepository;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/donation-center")
@RequiredArgsConstructor
public class DonationCenterController {

  private final ClothingDonationRepository clothingDonationRepository;
  private final DonationUserRepository donationUserRepository;
  private final ObjectMapper objectMapper;

  public record DonationCenterItem(
      Long id,
      String clothingType,
      Integer quantity,
      String itemCondition,
      String auditStatus,
      List<String> photos,
      String donorName,
      Long donorUserId,
      Long pointId,
      String remark,
      String createTime) {}

  @GetMapping("/items")
  public ApiResponse<List<DonationCenterItem>> items() {
    SecurityUtils.currentUser();
    List<ClothingDonation> list =
        clothingDonationRepository.findAll(Sort.by(Sort.Direction.DESC, "createTime"));
    List<DonationCenterItem> out =
        list.stream()
            .map(
                d -> {
                  DonationUser donor =
                      donationUserRepository.findById(d.getDonorUserId()).orElse(null);
                  String name =
                      donor != null && donor.getRealName() != null && !donor.getRealName().isBlank()
                          ? donor.getRealName()
                          : ("用户" + d.getDonorUserId());
                  return new DonationCenterItem(
                      d.getId(),
                      d.getClothingType(),
                      d.getQuantity(),
                      d.getItemCondition(),
                      d.getAuditStatus().name(),
                      parsePhotos(d.getPhotoUrls()),
                      name,
                      d.getDonorUserId(),
                      d.getPointId(),
                      d.getRemark(),
                      d.getCreateTime() != null ? d.getCreateTime().toString() : "");
                })
            .toList();
    return ApiResponse.success(out);
  }

  private List<String> parsePhotos(String raw) {
    if (raw == null || raw.isBlank()) {
      return Collections.emptyList();
    }
    try {
      return objectMapper.readValue(raw, new TypeReference<>() {});
    } catch (Exception e) {
      return Collections.emptyList();
    }
  }
}
