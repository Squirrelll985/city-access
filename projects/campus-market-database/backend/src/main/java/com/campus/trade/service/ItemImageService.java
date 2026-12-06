package com.campus.trade.service;

import com.campus.trade.entity.Item;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.repository.ItemRepository;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ItemImageService {

    private static final Set<String> ALLOWED = Set.of("image/jpeg", "image/png", "image/gif", "image/webp");

    private final ItemRepository itemRepository;
    private final Path itemsDir;

    public ItemImageService(
            ItemRepository itemRepository, @Value("${app.upload-dir:uploads}") String uploadDir) {
        this.itemRepository = itemRepository;
        this.itemsDir = Paths.get(uploadDir, "items").toAbsolutePath().normalize();
    }

    @PostConstruct
    void initDir() throws IOException {
        Files.createDirectories(itemsDir);
    }

    @Transactional
    public Item uploadImage(String itemId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }
        String contentType = file.getContentType();
        if (!isAllowedImage(contentType, file.getOriginalFilename())) {
            throw new BusinessException("仅支持 JPG、PNG、GIF、WEBP 图片");
        }
        Item item = itemRepository
                .findByIdWithSeller(itemId)
                .orElseThrow(() -> new BusinessException("商品不存在"));

        String ext = extensionFor(contentType, file.getOriginalFilename());
        deleteExistingFiles(itemId);
        String filename = itemId + ext;
        Path target = itemsDir.resolve(filename).normalize();
        if (!target.startsWith(itemsDir)) {
            throw new BusinessException("非法文件路径");
        }
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BusinessException("图片保存失败：" + e.getMessage());
        }
        item.setImageUrl("/uploads/items/" + filename);
        return itemRepository.save(item);
    }

    @Transactional
    public Item removeImage(String itemId) {
        Item item = itemRepository
                .findByIdWithSeller(itemId)
                .orElseThrow(() -> new BusinessException("商品不存在"));
        deleteExistingFiles(itemId);
        item.setImageUrl(null);
        return itemRepository.save(item);
    }

    public void purgeFiles(String itemId) {
        deleteExistingFiles(itemId);
    }

    private void deleteExistingFiles(String itemId) {
        String[] exts = {".jpg", ".jpeg", ".png", ".gif", ".webp"};
        for (String ext : exts) {
            Path p = itemsDir.resolve(itemId + ext).normalize();
            if (p.startsWith(itemsDir)) {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    /* ignore */
                }
            }
        }
    }

    private boolean isAllowedImage(String contentType, String originalName) {
        if (contentType != null && ALLOWED.contains(contentType.toLowerCase(Locale.ROOT))) {
            return true;
        }
        if (originalName == null) {
            return false;
        }
        String lower = originalName.toLowerCase(Locale.ROOT);
        return lower.endsWith(".jpg")
                || lower.endsWith(".jpeg")
                || lower.endsWith(".png")
                || lower.endsWith(".gif")
                || lower.endsWith(".webp");
    }

    private String extensionFor(String contentType, String originalName) {
        if (contentType != null) {
            return switch (contentType.toLowerCase(Locale.ROOT)) {
                case "image/png" -> ".png";
                case "image/gif" -> ".gif";
                case "image/webp" -> ".webp";
                default -> extensionFromFilename(originalName);
            };
        }
        return extensionFromFilename(originalName);
    }

    private String extensionFromFilename(String originalName) {
        if (originalName != null) {
            String lower = originalName.toLowerCase(Locale.ROOT);
            if (lower.endsWith(".png")) {
                return ".png";
            }
            if (lower.endsWith(".gif")) {
                return ".gif";
            }
            if (lower.endsWith(".webp")) {
                return ".webp";
            }
            if (lower.endsWith(".jpeg") || lower.endsWith(".jpg")) {
                return ".jpg";
            }
        }
        return ".jpg";
    }
}
