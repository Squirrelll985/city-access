package com.example.cloudmall.service;

import com.example.cloudmall.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 本地图片上传：按年月归档，返回可直接访问的 /uploads/** 地址
 */
@Service
public class UploadService {

    private static final Set<String> ALLOWED = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");

    @Value("${cloudmall.upload-dir}")
    private String uploadDir;

    public String save(MultipartFile file) {
        String original = file.getOriginalFilename();
        int dot = original == null ? -1 : original.lastIndexOf('.');
        String ext = dot > -1 ? original.substring(dot).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED.contains(ext)) {
            throw new BizException("仅支持 jpg/jpeg/png/gif/webp 格式的图片");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new BizException("图片大小不能超过 5MB");
        }
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        Path dir = Paths.get(uploadDir, month).toAbsolutePath().normalize();
        String name = UUID.randomUUID().toString().replace("-", "") + ext;
        try {
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(name).toFile());
        } catch (IOException e) {
            throw new BizException("图片保存失败，请重试");
        }
        return "/uploads/" + month + "/" + name;
    }
}
