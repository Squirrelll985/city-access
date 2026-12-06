package com.college.share.service;

import com.college.share.common.BizException;
import com.college.share.domain.ActivityType;
import com.college.share.dto.ActivityDetailView;
import com.college.share.dto.ActivitySaveRequest;
import com.college.share.dto.PageResult;
import com.college.share.entity.MarketingActivity;
import com.college.share.mapper.FavoriteActivityMapper;
import com.college.share.mapper.MarketingActivityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ActivityService {

    private final MarketingActivityMapper activityMapper;
    private final FavoriteActivityMapper favoriteActivityMapper;

    public PageResult<MarketingActivity> page(String keyword, String activityType, String sort, int page, int pageSize) {
        if (activityType != null && !activityType.isBlank()) {
            ActivityType.fromCode(activityType);
        }
        String sortKey = "ENDING_SOON".equalsIgnoreCase(sort) ? "ENDING_SOON" : "HEAT";
        var pa = normalizePage(page, pageSize);
        long total = activityMapper.countSearch(emptyToNull(keyword), emptyToNull(activityType));
        var records = activityMapper.search(emptyToNull(keyword), emptyToNull(activityType), sortKey, pa.offset(), pa.ps());
        return new PageResult<>(records, total, pa.p(), pa.ps());
    }

    public ActivityDetailView getDetail(long id, Long currentUserId) {
        MarketingActivity a = activityMapper.findById(id);
        if (a == null) {
            throw new BizException("活动不存在");
        }
        if (a.getStatus() != null && a.getStatus() == 0) {
            throw new BizException("活动已下架");
        }
        activityMapper.incrementHeat(id, 1);
        int heat = a.getHeatScore() == null ? 0 : a.getHeatScore();
        a.setHeatScore(heat + 1);

        Boolean favorited = null;
        if (currentUserId != null) {
            favorited = favoriteActivityMapper.exists(currentUserId, id) > 0;
        }
        return new ActivityDetailView(a, favorited);
    }

    public PageResult<MarketingActivity> myPublished(long userId, int page, int pageSize) {
        var pa = normalizePage(page, pageSize);
        long total = activityMapper.countByCreator(userId);
        var records = activityMapper.listByCreator(userId, pa.offset(), pa.ps());
        return new PageResult<>(records, total, pa.p(), pa.ps());
    }

    public PageResult<MarketingActivity> myFavorites(long userId, int page, int pageSize) {
        var pa = normalizePage(page, pageSize);
        long total = favoriteActivityMapper.countFavoriteActivities(userId);
        var records = favoriteActivityMapper.listFavoriteActivities(userId, pa.offset(), pa.ps());
        return new PageResult<>(records, total, pa.p(), pa.ps());
    }

    @Transactional
    public long create(long userId, ActivitySaveRequest req) {
        ActivityType.fromCode(req.getActivityType());
        MarketingActivity a = MarketingActivity.builder()
                .title(req.getTitle().trim())
                .platform(req.getPlatform().trim())
                .activityType(req.getActivityType().trim())
                .description(req.getDescription())
                .linkUrl(req.getLinkUrl())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .heatScore(0)
                .creatorId(userId)
                .status(1)
                .build();
        activityMapper.insert(a);
        return a.getId();
    }

    @Transactional
    public void update(long userId, long id, ActivitySaveRequest req) {
        MarketingActivity old = activityMapper.findById(id);
        if (old == null) {
            throw new BizException("活动不存在");
        }
        if (!old.getCreatorId().equals(userId)) {
            throw new BizException("无权修改他人发布的活动");
        }
        ActivityType.fromCode(req.getActivityType());
        MarketingActivity a = MarketingActivity.builder()
                .id(id)
                .title(req.getTitle().trim())
                .platform(req.getPlatform().trim())
                .activityType(req.getActivityType().trim())
                .description(req.getDescription())
                .linkUrl(req.getLinkUrl())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .build();
        activityMapper.update(a);
    }

    @Transactional
    public void delete(long userId, long id) {
        MarketingActivity old = activityMapper.findById(id);
        if (old == null) {
            throw new BizException("活动不存在");
        }
        if (!old.getCreatorId().equals(userId)) {
            throw new BizException("无权删除");
        }
        activityMapper.delete(id);
    }

    @Transactional
    public boolean toggleFavorite(long userId, long activityId) {
        if (activityMapper.findById(activityId) == null) {
            throw new BizException("活动不存在");
        }
        int ex = favoriteActivityMapper.exists(userId, activityId);
        if (ex > 0) {
            favoriteActivityMapper.delete(userId, activityId);
            return false;
        }
        favoriteActivityMapper.insert(userId, activityId);
        activityMapper.incrementHeat(activityId, 2);
        return true;
    }

    private static String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static PageArgs normalizePage(int page, int pageSize) {
        int p = Math.max(page, 1);
        int ps = Math.min(Math.max(pageSize, 1), 50);
        return new PageArgs(p, ps, (p - 1) * ps);
    }

    private record PageArgs(int p, int ps, int offset) {}
}
