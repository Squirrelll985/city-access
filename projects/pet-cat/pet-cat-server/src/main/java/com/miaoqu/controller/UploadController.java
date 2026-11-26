package com.miaoqu.controller;

import com.miaoqu.common.BizException;
import com.miaoqu.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 图片上传接口
 */
@RestController
@RequestMapping("/api/upload")
public class UploadController {

    @Value("${miaoqu.upload.path:./upload/}")
    private String uploadPath;

    private static final String[] ALLOW = {".jpg", ".jpeg", ".png", ".gif", ".webp"};

    /**
     * 上传单张图片，返回可直接访问的相对地址
     */
    @PostMapping("/image")
    public Result<Map<String, String>> image(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的图片");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String suffix = name.contains(".") ? name.substring(name.lastIndexOf(".")).toLowerCase() : "";
        boolean allowed = false;
        for (String a : ALLOW) {
            if (a.equals(suffix)) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            throw new BizException("仅支持 jpg、png、gif、webp 格式的图片");
        }
        String day = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String fileName = UUID.randomUUID().toString().replace("-", "") + suffix;
        File dir = new File(uploadPath, "temp/" + day);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException("上传目录创建失败");
        }
        File dest = new File(dir, fileName);
        try {
            file.transferTo(dest.getAbsoluteFile());
        } catch (IOException e) {
            throw new BizException("图片保存失败，请重试");
        }
        Map<String, String> data = new HashMap<>(4);
        String url = "/upload/temp/" + day + "/" + fileName;
        data.put("url", url);
        data.put("name", name);
        return Result.success("上传成功", data);
    }
}
