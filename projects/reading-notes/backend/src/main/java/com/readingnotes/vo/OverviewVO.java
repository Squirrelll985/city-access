package com.readingnotes.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class OverviewVO {
    private long noteCount;
    private long likeCount;
    private long favoriteCount;
    private long viewCount;
    private long commentCount;
    private long weekNotes;
    private List<CategoryStat> categories;
}
