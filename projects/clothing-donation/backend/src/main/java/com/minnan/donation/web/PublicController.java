package com.minnan.donation.web;

import com.minnan.donation.repo.DonationPointRepository;
import com.minnan.donation.repo.NoticeRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

  private final DonationPointRepository donationPointRepository;
  private final NoticeRepository noticeRepository;

  @GetMapping("/points")
  public ApiResponse<?> points() {
    return ApiResponse.success(donationPointRepository.findByEnabledTrueOrderByIdAsc());
  }

  @GetMapping("/notices")
  public ApiResponse<?> notices() {
    return ApiResponse.success(noticeRepository.findAllByOrderByPublishTimeDesc());
  }
}
