package com.minnan.donation.service;

import com.minnan.donation.config.AppProperties;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class FileStorageService {

  private final AppProperties appProperties;
  private Path root;

  @PostConstruct
  public void init() throws IOException {
    root = Path.of(appProperties.getUploadDir()).toAbsolutePath().normalize();
    Files.createDirectories(root);
  }

  /** 返回可访问的相对 URL 路径，如 /uploads/xxx.jpg */
  public String store(MultipartFile file) throws IOException {
    if (file == null || file.isEmpty()) {
      throw new IllegalArgumentException("文件为空");
    }
    String original = file.getOriginalFilename();
    String ext = "";
    if (original != null && original.contains(".")) {
      ext = original.substring(original.lastIndexOf('.'));
    }
    String name = UUID.randomUUID() + ext;
    Path target = root.resolve(name);
    Files.copy(file.getInputStream(), target);
    return "/uploads/" + name;
  }
}
