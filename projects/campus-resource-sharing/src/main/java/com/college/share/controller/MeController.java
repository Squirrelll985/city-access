package com.college.share.controller;

import com.college.share.common.ApiResult;
import com.college.share.dto.PageResult;
import com.college.share.dto.PostListItem;
import com.college.share.entity.MarketingActivity;
import com.college.share.service.ActivityService;
import com.college.share.service.PostService;
import com.college.share.web.RequestUser;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
@Tag(name = "个人中心", description = "我发布的活动、收藏与帖子")
@SecurityRequirement(name = "bearer-jwt")
public class MeController {

    private final ActivityService activityService;
    private final PostService postService;

    @GetMapping("/activities")
    public ApiResult<PageResult<MarketingActivity>> myActivities(
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        long uid = RequestUser.requireUserId(request);
        return ApiResult.ok(activityService.myPublished(uid, page, pageSize));
    }

    @GetMapping("/favorite-activities")
    public ApiResult<PageResult<MarketingActivity>> myFavorites(
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        long uid = RequestUser.requireUserId(request);
        return ApiResult.ok(activityService.myFavorites(uid, page, pageSize));
    }

    @GetMapping("/posts")
    public ApiResult<PageResult<PostListItem>> myPosts(
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        long uid = RequestUser.requireUserId(request);
        return ApiResult.ok(postService.myPosts(uid, page, pageSize));
    }
}
