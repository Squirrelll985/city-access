package com.campus.lostfound.controller;

import com.campus.lostfound.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 图片上传
 */
@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private static final List<String> ALLOW_EXT = Arrays.asList(".jpg", ".jpeg", ".png", ".gif", ".bmp");

    @Value("${lostfound.upload.path}")
    private String uploadPath;

    @Value("${lostfound.url-prefix}")
    private String urlPrefix;

    @PostMapping
    public Result upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择要上传的图片");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.lastIndexOf('.') > -1) {
            ext = original.substring(original.lastIndexOf('.')).toLowerCase();
        }
        if (!ALLOW_EXT.contains(ext)) {
            return Result.error("只支持 jpg、jpeg、png、gif、bmp 格式的图片");
        }
        File dir = new File(uploadPath);
        if (!dir.exists() && !dir.mkdirs()) {
            return Result.error("上传目录创建失败，请检查 lostfound.upload.path 配置");
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
        file.transferTo(new File(dir, fileName));
        Map<String, Object> data = new HashMap<>(2);
        data.put("url", urlPrefix + fileName);
        return Result.ok(data);
    }
}
