package com.lab.service.impl;

import com.lab.common.BizException;
import com.lab.service.FileService;
import com.lab.vo.UploadVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传实现：保存到工作目录 upload/yyyy/MM/uuid.ext
 */
@Slf4j
@Service
public class FileServiceImpl implements FileService {

    /** 允许的图片扩展名 */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    /** 单文件最大 5MB */
    private static final long MAX_SIZE = 5L * 1024 * 1024;

    /** 上传根目录，application.yml 中配置为相对路径 ./upload */
    @Value("${file.upload-dir:./upload}")
    private String uploadDir;

    @Override
    public UploadVO upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException("文件大小不能超过 5MB");
        }

        String originalFilename = file.getOriginalFilename();
        String extension = getExtension(originalFilename);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BizException("只支持 jpg、jpeg、png、gif、webp 格式的图片");
        }

        LocalDate today = LocalDate.now();
        String year = today.format(DateTimeFormatter.ofPattern("yyyy"));
        String month = today.format(DateTimeFormatter.ofPattern("MM"));
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;

        // 上传根目录：application.yml 中 file.upload-dir 配置的相对路径 ./upload
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path targetDir = root.resolve(year).resolve(month);
        try {
            Files.createDirectories(targetDir);
            Path target = targetDir.resolve(storedName);
            file.transferTo(target);
            log.info("文件上传成功：{}", target);
        } catch (IOException e) {
            log.error("文件保存失败", e);
            throw new BizException("文件上传失败，请稍后重试");
        }

        String url = "/upload/" + year + "/" + month + "/" + storedName;
        String displayName = StringUtils.hasText(originalFilename) ? originalFilename : storedName;
        return new UploadVO(url, displayName);
    }

    /** 取小写扩展名 */
    private String getExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int index = filename.lastIndexOf('.');
        if (index < 0 || index == filename.length() - 1) {
            return "";
        }
        return filename.substring(index + 1).toLowerCase();
    }
}
