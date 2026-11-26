package com.blog.service;

import com.blog.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传：校验扩展名与文件头魔数，按日期目录保存。
 */
@Service
public class FileService {

    private static final List<String> ALLOWED_EXTENSIONS =
            Arrays.asList("jpg", "jpeg", "png", "gif", "webp", "bmp");

    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    private final Path root;

    private final String baseUrl;

    public FileService(@Value("${blog.upload.path:./uploads/}") String uploadPath,
                       @Value("${blog.upload.base-url:/uploads/}") String baseUrl) {
        this.root = Paths.get(uploadPath).toAbsolutePath().normalize();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
    }

    public Map<String, Object> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(400, "文件大小不能超过 5MB");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String extension = extensionOf(original);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(400, "仅支持 jpg、jpeg、png、gif、webp、bmp 格式的图片");
        }
        try (InputStream in = file.getInputStream()) {
            byte[] header = new byte[12];
            int read = in.read(header);
            if (read < 4 || !matchesMagic(header, extension)) {
                throw new BusinessException(400, "文件内容与扩展名不符，已拒绝上传");
            }
        } catch (IOException e) {
            throw new BusinessException(500, "读取上传文件失败");
        }

        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path directory = root.resolve(datePath);
        Path target = directory.resolve(fileName);
        try {
            Files.createDirectories(directory);
            file.transferTo(target.toFile());
        } catch (IOException e) {
            throw new BusinessException(500, "保存文件失败：" + e.getMessage());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("url", baseUrl + datePath + "/" + fileName);
        result.put("name", fileName);
        result.put("size", file.getSize());
        return result;
    }

    private String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            throw new BusinessException(400, "无法识别文件类型");
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private boolean matchesMagic(byte[] header, String extension) {
        switch (extension) {
            case "jpg":
            case "jpeg":
                return (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
            case "png":
                return (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G';
            case "gif":
                return header[0] == 'G' && header[1] == 'I' && header[2] == 'F';
            case "bmp":
                return header[0] == 'B' && header[1] == 'M';
            case "webp":
                return header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                        && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
            default:
                return false;
        }
    }
}
