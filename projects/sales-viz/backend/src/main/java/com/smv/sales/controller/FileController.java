package com.smv.sales.controller;

import com.smv.sales.common.BizException;
import com.smv.sales.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传接口
 */
@RestController
@RequestMapping("/api")
public class FileController {

    @Value("${smv.upload.path}")
    private String uploadPath;

    @PostMapping("/upload/image")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的图片");
        }
        String original = file.getOriginalFilename();
        String suffix = ".jpg";
        if (original != null && original.contains(".")) {
            suffix = original.substring(original.lastIndexOf('.')).toLowerCase();
        }
        if (!suffix.matches("\\.(jpg|jpeg|png|gif|webp)")) {
            throw new BizException("仅支持 jpg、png、gif、webp 格式的图片");
        }
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        File dir = new File(uploadPath, month);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException("上传目录创建失败");
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + suffix;
        try {
            file.transferTo(new File(dir, fileName));
        } catch (Exception e) {
            throw new BizException("文件保存失败");
        }
        Map<String, String> data = new HashMap<>();
        data.put("url", "/uploads/" + month + "/" + fileName);
        return Result.ok(data);
    }
}
