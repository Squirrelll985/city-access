package com.campus.trade.web;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 显式读取磁盘图片，避免 Windows 中文路径下静态资源映射偶发失效。
 */
@RestController
public class ItemImageFileController {

    private final Path itemsDir;

    public ItemImageFileController(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.itemsDir = Paths.get(uploadDir, "items").toAbsolutePath().normalize();
    }

    @GetMapping("/uploads/items/{filename}")
    public ResponseEntity<Resource> serve(@PathVariable String filename) throws IOException {
        if (filename == null || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return ResponseEntity.notFound().build();
        }
        Path file = itemsDir.resolve(filename).normalize();
        if (!file.startsWith(itemsDir) || !Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }
        String mime = Files.probeContentType(file);
        if (mime == null) {
            mime = "image/jpeg";
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(mime))
                .cacheControl(CacheControl.noCache())
                .body(new FileSystemResource(file));
    }
}
