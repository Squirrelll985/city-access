package com.campus.trade.web;

import com.campus.trade.announcement.BulletinService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/announcements")
public class BulletinPublicController {

    private final BulletinService bulletinService;

    public BulletinPublicController(BulletinService bulletinService) {
        this.bulletinService = bulletinService;
    }

    @GetMapping
    public ResponseEntity<?> list() {
        return ResponseEntity.ok(bulletinService.listPublic());
    }
}
