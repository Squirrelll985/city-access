package com.minnan.donation.web;

import com.minnan.donation.service.FileStorageService;
import java.io.IOException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {

  private final FileStorageService fileStorageService;

  @PostMapping
  public ApiResponse<Map<String, String>> upload(@RequestParam("file") MultipartFile file)
      throws IOException {
    SecurityUtils.currentUser();
    String url = fileStorageService.store(file);
    return ApiResponse.success(Map.of("url", url));
  }
}
