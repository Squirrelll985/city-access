package com.readingnotes.controller;

import com.readingnotes.common.Result;
import com.readingnotes.common.UserContext;
import com.readingnotes.security.LoginRequired;
import com.readingnotes.service.StatsService;
import com.readingnotes.vo.OverviewVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    @LoginRequired
    public Result<OverviewVO> overview() {
        return Result.ok(statsService.overview(UserContext.requireUserId()));
    }
}
