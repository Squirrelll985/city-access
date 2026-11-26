package com.readingnotes.vo;

import lombok.Data;

/**
 * 个人主页统计行的查询结果。
 */
@Data
public class OverviewRow {
    private long noteCount;
    private long likeCount;
    private long favoriteCount;
    private long viewCount;
    private long commentCount;
    private long weekNotes;
}
