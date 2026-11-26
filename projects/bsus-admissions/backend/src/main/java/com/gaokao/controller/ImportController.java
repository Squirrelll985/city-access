package com.gaokao.controller;

import com.gaokao.common.R;
import com.gaokao.security.RequireRole;
import com.gaokao.service.ImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 管理员批量导入
 */
@RestController
@RequestMapping("/api/admin/import")
@RequireRole("ADMIN")
@RequiredArgsConstructor
public class ImportController {

    private final ImportService importService;

    @PostMapping("/university")
    public R<Map<String, Object>> importUniversity(@RequestParam("file") MultipartFile file) {
        Map<String, Object> result = importService.importUniversity(file);
        String message = "导入完成：成功 " + result.get("success") + " 条，失败 " + result.get("failed") + " 条";
        return R.ok(message, result);
    }
}
