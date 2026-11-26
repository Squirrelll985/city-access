package com.gaokao.controller;

import com.gaokao.common.BizException;
import com.gaokao.entity.SysFile;
import com.gaokao.mapper.SysFileMapper;
import com.gaokao.security.UserContext;
import com.gaokao.common.R;
import com.gaokao.security.RequireRole;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 图片上传（宿舍实景等）
 * 文件保存到 gaokao.upload.dir 下，返回 /uploads/** 相对路径
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/upload")
@RequireRole("ADMIN")
@lombok.RequiredArgsConstructor
public class UploadController {

    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    private final SysFileMapper fileMapper;

    @Value("${gaokao.upload.dir:./uploads}")
    private String uploadDir;

    @PostMapping("/image")
    public R<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file,
                                              @RequestParam(defaultValue = "common") String scene) {
        if (file == null || file.isEmpty()) {
            throw BizException.of("请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw BizException.of("图片不能超过 5MB");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED.contains(ext)) {
            throw BizException.of("只支持 jpg / png / webp / gif 格式的图片");
        }
        String folder = scene.replaceAll("[^a-zA-Z0-9_-]", "");
        if (folder.isEmpty()) {
            folder = "common";
        }
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Path dir = Paths.get(uploadDir, folder).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(filename).toFile());
        } catch (IOException e) {
            log.error("图片保存失败", e);
            throw BizException.of("图片保存失败，请重试");
        }
        String url = "/uploads/" + folder + "/" + filename;

        // 记录到文件资源表，后台「文件管理」可查看
        SysFile record = new SysFile();
        record.setFileName(original == null ? filename : original);
        record.setPath(url);
        record.setFileType(folder);
        record.setSize(file.getSize());
        record.setUploaderId(UserContext.get() == null ? null : UserContext.get().getUserId());
        fileMapper.insert(record);

        Map<String, String> data = new LinkedHashMap<>();
        data.put("url", url);
        data.put("name", original);
        data.put("id", String.valueOf(record.getId()));
        return R.ok("上传成功", data);
    }
}
