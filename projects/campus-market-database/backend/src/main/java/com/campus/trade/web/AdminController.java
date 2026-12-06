package com.campus.trade.web;

import com.campus.trade.announcement.Bulletin;
import com.campus.trade.announcement.BulletinService;
import com.campus.trade.dto.ItemResponse;
import com.campus.trade.dto.StatsResponse;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.repository.UserRepository;
import com.campus.trade.security.AuthInterceptor;
import com.campus.trade.security.AuthUser;
import com.campus.trade.service.TradeService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final TradeService tradeService;
    private final UserRepository userRepository;
    private final BulletinService bulletinService;

    public AdminController(
            TradeService tradeService,
            UserRepository userRepository,
            BulletinService bulletinService) {
        this.tradeService = tradeService;
        this.userRepository = userRepository;
        this.bulletinService = bulletinService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> dashboard() {
        StatsResponse stats = tradeService.aggregateStats();
        long users = userRepository.count();
        return ResponseEntity.ok(
                Map.of("stats", stats, "userCount", users, "tip", "管理员可维护公告、查看全站统计与订单"));
    }

    @GetMapping("/bulletins")
    public ResponseEntity<?> listBulletins() {
        return ResponseEntity.ok(bulletinService.listPublic());
    }

    @PostMapping("/bulletins")
    public ResponseEntity<Bulletin> addBulletin(@RequestBody Map<String, String> body) {
        String title = body.getOrDefault("title", "新公告");
        String content = body.getOrDefault("content", "");
        if (content.isBlank()) {
            throw new BusinessException("内容不能为空");
        }
        return ResponseEntity.ok(bulletinService.add(title, content));
    }

    @DeleteMapping("/bulletins/{id}")
    public ResponseEntity<Void> deleteBulletin(@PathVariable String id) {
        bulletinService.remove(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping(value = "/items/{itemId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ItemResponse> uploadItemImage(
            HttpServletRequest request, @PathVariable String itemId, @RequestParam("file") MultipartFile file) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        return ResponseEntity.ok(tradeService.uploadItemImage(itemId, file, auth));
    }

    @DeleteMapping("/items/{itemId}/image")
    public ResponseEntity<ItemResponse> removeItemImage(HttpServletRequest request, @PathVariable String itemId) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        return ResponseEntity.ok(tradeService.removeItemImage(itemId, auth));
    }
}
