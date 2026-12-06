package com.college.share.dto;

import com.college.share.entity.MarketingActivity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActivityDetailView {
    private MarketingActivity activity;
    /** 传入登录用户 id 时返回是否已收藏；未登录为 null */
    private Boolean favoritedByMe;
}
