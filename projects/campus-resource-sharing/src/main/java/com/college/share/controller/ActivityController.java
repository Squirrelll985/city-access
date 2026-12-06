package com.college.share.controller;

import com.college.share.common.ApiResult;
import com.college.share.dto.ActivityDetailView;
import com.college.share.dto.ActivitySaveRequest;
import com.college.share.dto.PageResult;
import com.college.share.entity.MarketingActivity;
import com.college.share.service.ActivityService;
import com.college.share.web.OptionalAuth;
import com.college.share.web.RequestUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/activities")
@RequiredArgsConstructor
@Tag(name = "营销活动", description = "优惠/抢购信息；列表支持按热度或即将结束排序")
public class ActivityController {

    private final ActivityService activityService;
    private final OptionalAuth optionalAuth;

    @GetMapping
    @Operation(summary = "活动分页列表")
    public ApiResult<PageResult<MarketingActivity>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String activityType,
            @Parameter(description = "排序：HEAT 热度（默认），ENDING_SOON 即将结束")
            @RequestParam(defaultValue = "HEAT") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResult.ok(activityService.page(keyword, activityType, sort, page, pageSize));
    }

    @GetMapping("/{id}")
    @Operation(summary = "活动详情", description = "可选带 Authorization，返回 favoritedByMe")
    public ApiResult<ActivityDetailView> detail(
            @PathVariable long id,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        var uid = optionalAuth.userIdFromHeader(authorization).orElse(null);
        return ApiResult.ok(activityService.getDetail(id, uid));
    }

    @PostMapping
    public ApiResult<Map<String, Long>> create(HttpServletRequest request,
                                               @Valid @RequestBody ActivitySaveRequest req) {
        long uid = RequestUser.requireUserId(request);
        long id = activityService.create(uid, req);
        return ApiResult.ok(Map.of("id", id));
    }

    @PutMapping("/{id}")
    public ApiResult<Void> update(HttpServletRequest request, @PathVariable long id,
                                  @Valid @RequestBody ActivitySaveRequest req) {
        long uid = RequestUser.requireUserId(request);
        activityService.update(uid, id, req);
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResult<Void> delete(HttpServletRequest request, @PathVariable long id) {
        long uid = RequestUser.requireUserId(request);
        activityService.delete(uid, id);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/favorite")
    public ApiResult<Map<String, Boolean>> favorite(HttpServletRequest request, @PathVariable long id) {
        long uid = RequestUser.requireUserId(request);
        boolean on = activityService.toggleFavorite(uid, id);
        return ApiResult.ok(Map.of("favorited", on));
    }
}
